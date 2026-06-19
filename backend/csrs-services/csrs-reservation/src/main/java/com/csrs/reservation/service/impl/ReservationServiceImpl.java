package com.csrs.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.reservation.domain.Reservation;
import com.csrs.reservation.dto.CreateReservationDTO;
import com.csrs.reservation.dto.ReservationDTO;
import com.csrs.reservation.repository.ReservationMapper;
import com.csrs.reservation.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import com.csrs.room.repository.SeatMapper;
import com.csrs.room.repository.StudyRoomMapper;
import com.csrs.room.domain.Seat;
import com.csrs.room.domain.StudyRoom;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final SeatMapper seatMapper;
    private final StudyRoomMapper roomMapper;
    private final RedissonClient redissonClient;
    private final RabbitTemplate rabbitTemplate;

    private static final int MAX_DAILY_RESERVATIONS = 2;
    private static final int MAX_HOURS = 4;
    private static final int CHECKIN_WINDOW_MINUTES = 15;

    @Override
    @Transactional
    public ReservationDTO create(CreateReservationDTO dto) {
        // 1. 校验信用分（由Gateway层提前校验，这里二次确认）
        // 2. 校验当日预约次数
        int todayCount = reservationMapper.countTodayReservations(dto.getUserId(), dto.getDate());
        if (todayCount >= MAX_DAILY_RESERVATIONS) {
            throw new BusinessException(4001, "今日预约次数已达上限（" + MAX_DAILY_RESERVATIONS + "次）");
        }

        // 3. 校验时段长度
        long hours = java.time.Duration.between(dto.getStartTime(), dto.getEndTime()).toHours();
        if (hours > MAX_HOURS) {
            throw new BusinessException(4002, "单次预约最长" + MAX_HOURS + "小时");
        }

        // 4. 分布式锁防超卖
        String lockKey = String.format("lock:seat:%d:%s:%s", dto.getSeatId(), dto.getDate(), dto.getStartTime());
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (!lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                throw new BusinessException(4003, "系统繁忙，请稍后重试");
            }

            // 5. 检测冲突
            int conflicts = reservationMapper.countConflicts(dto.getSeatId(), dto.getDate(),
                    dto.getStartTime(), dto.getEndTime());
            if (conflicts > 0) {
                throw new BusinessException(4004, "该座位在所选时段已被预约，请选择其他座位或时段");
            }

            // 6. 创建预约
            Reservation reservation = Reservation.builder()
                    .userId(dto.getUserId())
                    .roomId(dto.getRoomId())
                    .seatId(dto.getSeatId())
                    .reservationDate(dto.getDate())
                    .startTime(dto.getStartTime())
                    .endTime(dto.getEndTime())
                    .status(0)  // 待签到
                    .build();

            reservationMapper.insert(reservation);
            // 更新座位状态为已预约
            Seat seat = seatMapper.selectById(dto.getSeatId());
            if (seat != null) {
                seat.setStatus(2);
                seatMapper.updateById(seat);
            }
            // 减少可用座位数
            StudyRoom room = roomMapper.selectById(dto.getRoomId());
            if (room != null && room.getAvailableSeats() > 0) {
                room.setAvailableSeats(room.getAvailableSeats() - 1);
                roomMapper.updateById(room);
            }
            log.info("预约创建成功: reservationId={}, userId={}, seatId={}",
                    reservation.getId(), dto.getUserId(), dto.getSeatId());

            return toDTO(reservation);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(5000, "系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional
    public ReservationDTO cancel(Long reservationId, Long userId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BusinessException(4005, "预约记录不存在");
        }
        if (!reservation.getUserId().equals(userId)) {
            throw new BusinessException(4006, "无权操作此预约");
        }

        reservation.cancel("用户主动取消");
        // 释放座位
        Seat s = seatMapper.selectById(reservation.getSeatId());
        if (s != null) { s.setStatus(1); seatMapper.updateById(s); }
        // 恢复可用座位数
        StudyRoom rm = roomMapper.selectById(reservation.getRoomId());
        if (rm != null && rm.getAvailableSeats() < rm.getTotalSeats()) {
            rm.setAvailableSeats(rm.getAvailableSeats() + 1);
            roomMapper.updateById(rm);
        }
        reservationMapper.updateById(reservation);

        log.info("预约取消: reservationId={}, userId={}", reservationId, userId);
        return toDTO(reservation);
    }

    @Override
    public ReservationDTO getById(Long id) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) throw new BusinessException(4005, "预约记录不存在");
        return toDTO(r);
    }

    @Override
    public Page<ReservationDTO> pageMyReservations(Long userId, int page, int size) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getUserId, userId)
                .orderByDesc(Reservation::getCreatedAt);
        Page<Reservation> result = reservationMapper.selectPage(new Page<>(page, size), wrapper);
        return (Page<ReservationDTO>) result.convert(this::toDTO);
    }

    @Override
    @Transactional
    public void processNoShows() {
        List<Reservation> expired = reservationMapper.findExpiredUncheckedIn();
        for (Reservation r : expired) {
            r.markNoShow();
            reservationMapper.updateById(r);
            log.info("NoShow处理: reservationId={}, userId={}", r.getId(), r.getUserId());

            // 发布违规事件到RabbitMQ
            Map<String, Object> event = new HashMap<>();
            event.put("userId", r.getUserId());
            event.put("reservationId", r.getId());
            event.put("violationType", "NOSHOW");
            event.put("source", "AUTO");
            event.put("description",
                "预约时段已过未签到（预约日期:" + r.getReservationDate() +
                " 时段:" + r.getStartTime() + "-" + r.getEndTime() + "）");
            event.put("creditDeduction", 10);
            rabbitTemplate.convertAndSend("csrs.exchange", "violation.noshow", event);
        }
    }

    @Override
    @Transactional
    public void processAutoCheckouts() {
        List<Reservation> expired = reservationMapper.findExpiredUncheckedOut();
        for (Reservation r : expired) {
            r.checkOut();
            reservationMapper.updateById(r);
            log.info("自动签退: reservationId={}, userId={}", r.getId(), r.getUserId());

            // 检测是否早退（提前超过30分钟签退）
            if (r.isEarlyLeave()) {
                Map<String, Object> event = new HashMap<>();
                event.put("userId", r.getUserId());
                event.put("reservationId", r.getId());
                event.put("violationType", "EARLY_LEAVE");
                event.put("source", "AUTO");
                event.put("description",
                    "提前签退超过30分钟（预约日期:" + r.getReservationDate() +
                    " 预约结束:" + r.getEndTime() + " 实际签退:" + r.getActualEndTime() + "）");
                event.put("creditDeduction", 5);
                rabbitTemplate.convertAndSend("csrs.exchange", "violation.earlyleave", event);
            }
        }
    }

    private ReservationDTO toDTO(Reservation r) {
        return ReservationDTO.builder()
                .id(r.getId()).userId(r.getUserId()).roomId(r.getRoomId()).seatId(r.getSeatId())
                .reservationDate(r.getReservationDate()).startTime(r.getStartTime()).endTime(r.getEndTime())
                .status(r.getStatus()).actualStartTime(r.getActualStartTime())
                .actualEndTime(r.getActualEndTime())
                .cancelTime(r.getCancelTime()).cancelReason(r.getCancelReason())
                .createdAt(r.getCreatedAt()).build();
    }
}
