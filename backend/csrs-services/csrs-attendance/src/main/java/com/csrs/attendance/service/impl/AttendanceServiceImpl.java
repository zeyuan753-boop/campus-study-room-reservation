package com.csrs.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.attendance.domain.AttendanceRecord;
import com.csrs.attendance.dto.AttendanceDTO;
import com.csrs.attendance.dto.CheckInDTO;
import com.csrs.attendance.dto.CheckOutDTO;
import com.csrs.attendance.repository.AttendanceMapper;
import com.csrs.attendance.service.AttendanceService;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.reservation.domain.Reservation;
import com.csrs.reservation.repository.ReservationMapper;
import com.csrs.room.domain.Seat;
import com.csrs.room.domain.StudyRoom;
import com.csrs.room.repository.SeatMapper;
import com.csrs.room.repository.StudyRoomMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j @Service @RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final ReservationMapper reservationMapper;
    private final SeatMapper seatMapper;
    private final StudyRoomMapper roomMapper;
    private final RabbitTemplate rabbitTemplate;

    @Override @Transactional
    public AttendanceDTO checkIn(CheckInDTO dto) {
        // 查找或创建考勤记录
        AttendanceRecord r = attendanceMapper.selectOne(
            new LambdaQueryWrapper<AttendanceRecord>().eq(AttendanceRecord::getReservationId, dto.getReservationId()));
        if (r == null) {
            Reservation res = reservationMapper.selectById(dto.getReservationId());
            if (res == null) throw new BusinessException(5001, "预约记录不存在");
            r = AttendanceRecord.builder().reservationId(dto.getReservationId())
                .userId(res.getUserId()).seatId(res.getSeatId()).status(0).build();
            attendanceMapper.insert(r);
        }
        if (r.getStatus() != 0) throw new BusinessException(5002, "当前状态不可签到");

        BigDecimal lat = dto.getLatitude() != null ? dto.getLatitude() : BigDecimal.ZERO;
        BigDecimal lng = dto.getLongitude() != null ? dto.getLongitude() : BigDecimal.ZERO;
        r.checkIn(LocalDateTime.now(), lat, lng, dto.getDeviceInfo());
        attendanceMapper.updateById(r);

        // 更新预约状态: 待签到(0) -> 已签到(1)
        Reservation res = reservationMapper.selectById(dto.getReservationId());
        if (res != null) { res.setStatus(1); reservationMapper.updateById(res); }

        // 更新座位状态: 已预约(2) -> 使用中(3)
        if (r.getSeatId() != null) {
            Seat seat = seatMapper.selectById(r.getSeatId());
            if (seat != null) { seat.setStatus(3); seatMapper.updateById(seat); }
        }

        // 检测迟到（签到时间在预约开始后5-15分钟）
        if (res != null && res.isLate(r.getCheckInTime())) {
            r.setIsLate(1);
            attendanceMapper.updateById(r);
            Map<String, Object> event = new HashMap<>();
            event.put("userId", r.getUserId());
            event.put("reservationId", r.getReservationId());
            event.put("violationType", "LATE");
            event.put("source", "AUTO");
            event.put("description", "签到迟到（预约开始后5-15分钟）");
            event.put("creditDeduction", 3);
            rabbitTemplate.convertAndSend("csrs.exchange", "violation.late", event);
        }

        log.info("签到成功: reservationId={}, userId={}", dto.getReservationId(), r.getUserId());
        return toDTO(r);
    }

    @Override @Transactional
    public AttendanceDTO checkOut(CheckOutDTO dto) {
        AttendanceRecord r = attendanceMapper.selectOne(
            new LambdaQueryWrapper<AttendanceRecord>().eq(AttendanceRecord::getReservationId, dto.getReservationId()));
        if (r == null) throw new BusinessException(5001, "考勤记录不存在");
        if (r.getStatus() != 1) throw new BusinessException(5003, "当前状态不可签退");

        BigDecimal lat = dto.getLatitude() != null ? dto.getLatitude() : BigDecimal.ZERO;
        BigDecimal lng = dto.getLongitude() != null ? dto.getLongitude() : BigDecimal.ZERO;
        LocalDateTime checkoutTime = LocalDateTime.now();
        r.checkOut(checkoutTime, lat, lng);
        attendanceMapper.updateById(r);

        // 更新预约状态: 已签到(1) -> 已完成(2)
        Reservation res = reservationMapper.selectById(dto.getReservationId());
        if (res != null) {
            res.setActualEndTime(checkoutTime);
            res.setStatus(2);
            reservationMapper.updateById(res);

            // 检测早退（提前超过30分钟签退）
            if (res.isEarlyLeave()) {
                r.setIsEarlyLeave(1);
                attendanceMapper.updateById(r);
                Map<String, Object> event = new HashMap<>();
                event.put("userId", r.getUserId());
                event.put("reservationId", r.getReservationId());
                event.put("violationType", "EARLY_LEAVE");
                event.put("source", "AUTO");
                event.put("description", "提前签退超过30分钟");
                event.put("creditDeduction", 5);
                rabbitTemplate.convertAndSend("csrs.exchange", "violation.earlyleave", event);
            }
        }

        // 恢复座位状态: 使用中(3) -> 可用(1)，恢复可用座位数
        if (r.getSeatId() != null) {
            Seat seat = seatMapper.selectById(r.getSeatId());
            if (seat != null) {
                seat.setStatus(1); seatMapper.updateById(seat);
                StudyRoom room = roomMapper.selectById(seat.getRoomId());
                if (room != null) {
                    room.setAvailableSeats(Math.min(room.getTotalSeats(), room.getAvailableSeats() + 1));
                    roomMapper.updateById(room);
                }
            }
        }

        log.info("签退成功: reservationId={}", dto.getReservationId());
        return toDTO(r);
    }

    @Override
    public Page<AttendanceDTO> getMyRecords(Long userId, int page, int size) {
        LambdaQueryWrapper<AttendanceRecord> w = new LambdaQueryWrapper<>();
        w.eq(AttendanceRecord::getUserId, userId).orderByDesc(AttendanceRecord::getCreatedAt);
        Page<AttendanceRecord> result = attendanceMapper.selectPage(new Page<>(page, size), w);
        return (Page<AttendanceDTO>) result.convert(this::toDTO);
    }

    @Override @Transactional
    public void processNoShows() {
        var list = attendanceMapper.findExpiredNoShows();
        for (var r : list) {
            r.markNoShow();
            attendanceMapper.updateById(r);
            log.info("NoShow处理: reservationId={}", r.getReservationId());

            // 发布违规事件
            Map<String, Object> event = new HashMap<>();
            event.put("userId", r.getUserId());
            event.put("reservationId", r.getReservationId());
            event.put("violationType", "NOSHOW");
            event.put("source", "AUTO");
            event.put("description", "未在签到窗口期内签到");
            event.put("creditDeduction", 10);
            rabbitTemplate.convertAndSend("csrs.exchange", "violation.noshow", event);
        }
    }

    private AttendanceDTO toDTO(AttendanceRecord r) {
        return AttendanceDTO.builder()
            .id(r.getId()).reservationId(r.getReservationId()).userId(r.getUserId())
            .seatId(r.getSeatId()).status(r.getStatus())
            .checkInTime(r.getCheckInTime()).checkOutTime(r.getCheckOutTime())
            .checkInLatitude(r.getCheckInLatitude()).checkInLongitude(r.getCheckInLongitude())
            .actualDuration(r.getActualDuration()).isLate(r.getIsLate())
            .isEarlyLeave(r.getIsEarlyLeave()).createdAt(r.getCreatedAt()).build();
    }
}
