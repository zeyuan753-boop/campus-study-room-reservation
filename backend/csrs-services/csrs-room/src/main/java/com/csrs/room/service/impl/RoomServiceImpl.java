package com.csrs.room.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.room.domain.Seat;
import com.csrs.room.domain.StudyRoom;
import com.csrs.room.dto.RoomSearchDTO;
import com.csrs.room.dto.SeatDTO;
import com.csrs.room.dto.StudyRoomDTO;
import com.csrs.room.repository.SeatMapper;
import com.csrs.room.repository.StudyRoomMapper;
import com.csrs.room.service.RoomService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 自习室服务实现 — 提供自习室列表查询、详情查看、座位管理和缓存策略
 *
 * <p>核心功能：</p>
 * <ul>
 *   <li>自习室列表查询（支持校区/楼栋/关键词筛选）</li>
 *   <li>自习室详情 + 座位状态查询</li>
 *   <li>高级搜索（按日期/时段/设施筛选可预约自习室）</li>
 *   <li>自习室 CRUD（管理员）</li>
 *   <li>Redis 缓存热门自习室列表</li>
 * </ul>
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final StudyRoomMapper roomMapper;
    private final SeatMapper seatMapper;
    private final RedissonClient redissonClient;

    /** JSON 序列化工具 */
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** Redis 缓存 Key 前缀 */
    private static final String CACHE_ROOM_LIST = "room:list:";
    private static final String CACHE_ROOM_DETAIL = "room:detail:";

    /** 缓存过期时间（分钟） */
    private static final long CACHE_TTL_MINUTES = 10;

    // ==================== 查询 ====================

    @Override
    public Page<StudyRoomDTO> listRooms(String campus, String building, String keyword, int page, int size) {
        LambdaQueryWrapper<StudyRoom> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(campus)) {
            w.eq(StudyRoom::getCampus, campus);
        }
        if (StringUtils.hasText(building)) {
            w.eq(StudyRoom::getBuilding, building);
        }
        if (StringUtils.hasText(keyword)) {
            w.like(StudyRoom::getName, keyword);
        }
        w.eq(StudyRoom::getStatus, 1); // 仅查询开放的
        w.orderByDesc(StudyRoom::getAvailableSeats);

        Page<StudyRoom> result = roomMapper.selectPage(new Page<>(page, size), w);
        return (Page<StudyRoomDTO>) result.convert(this::toDTO);
    }

    @Override
    public StudyRoomDTO getRoomDetail(Long id) {
        // 先从 Redis 缓存中获取
        String cacheKey = CACHE_ROOM_DETAIL + id;
        RBucket<StudyRoomDTO> bucket = redissonClient.getBucket(cacheKey);
        StudyRoomDTO cached = bucket.get();
        if (cached != null) {
            log.debug("从缓存获取自习室详情：roomId={}", id);
            return cached;
        }

        StudyRoom r = roomMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(4000, "自习室不存在");
        }

        StudyRoomDTO dto = toDTO(r);

        // 写入缓存（10分钟）
        bucket.set(dto, CACHE_TTL_MINUTES, TimeUnit.MINUTES);

        return dto;
    }

    @Override
    public List<SeatDTO> getSeatsByRoom(Long roomId) {
        // 验证自习室存在
        if (roomMapper.selectById(roomId) == null) {
            throw new BusinessException(4000, "自习室不存在");
        }
        return seatMapper.findByRoom(roomId).stream()
                .map(this::toSeatDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<StudyRoomDTO> searchAvailableRooms(RoomSearchDTO searchDTO) {
        // 构建基础查询条件
        LambdaQueryWrapper<StudyRoom> w = new LambdaQueryWrapper<>();
        w.eq(StudyRoom::getStatus, 1); // 仅开放的自习室

        if (StringUtils.hasText(searchDTO.getCampus())) {
            w.eq(StudyRoom::getCampus, searchDTO.getCampus());
        }
        if (StringUtils.hasText(searchDTO.getBuilding())) {
            w.eq(StudyRoom::getBuilding, searchDTO.getBuilding());
        }
        if (StringUtils.hasText(searchDTO.getKeyword())) {
            w.like(StudyRoom::getName, searchDTO.getKeyword());
        }
        if (searchDTO.getMinAvailableSeats() != null && searchDTO.getMinAvailableSeats() > 0) {
            w.ge(StudyRoom::getAvailableSeats, searchDTO.getMinAvailableSeats());
        }

        w.orderByDesc(StudyRoom::getAvailableSeats);

        List<StudyRoom> rooms = roomMapper.selectList(w);

        // 按设施筛选（JSON 字段在应用层过滤）
        if (searchDTO.getFacilities() != null && !searchDTO.getFacilities().isEmpty()) {
            rooms = rooms.stream()
                    .filter(r -> hasAllFacilities(r.getFacilities(), searchDTO.getFacilities()))
                    .collect(Collectors.toList());
        }

        log.info("搜索可预约自习室：条件={}，结果数={}", searchDTO, rooms.size());
        return rooms.stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ==================== 管理操作 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyRoomDTO createRoom(StudyRoomDTO dto) {
        StudyRoom r = new StudyRoom();
        r.setName(dto.getName());
        r.setCampus(dto.getCampus());
        r.setBuilding(dto.getBuilding());
        r.setFloor(dto.getFloor());
        r.setTotalSeats(dto.getTotalSeats() != null ? dto.getTotalSeats() : 0);
        r.setAvailableSeats(dto.getTotalSeats() != null ? dto.getTotalSeats() : 0);
        r.setStatus(1); // 默认开放
        r.setFacilities(toJson(dto.getFacilities()));
        r.setDescription(dto.getDescription());
        r.setLongitude(dto.getLongitude());
        r.setLatitude(dto.getLatitude());

        roomMapper.insert(r);

        // 自动创建座位
        int totalSeats = r.getTotalSeats() != null ? r.getTotalSeats() : 0;
        for (int i = 1; i <= totalSeats; i++) {
            Seat seat = new Seat();
            seat.setRoomId(r.getId());
            seat.setSeatNumber(String.valueOf(i));
            seat.setSeatRow((i - 1) / 8 + 1);
            seat.setSeatColumn((i - 1) % 8 + 1);
            seat.setStatus(1);
            seatMapper.insert(seat);
        }

        log.info("自习室创建成功：{}（ID={}），座位数={}", r.getName(), r.getId(), totalSeats);
        return toDTO(r);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyRoomDTO updateRoom(Long id, StudyRoomDTO dto) {
        StudyRoom r = roomMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(4000, "自习室不存在");
        }

        if (StringUtils.hasText(dto.getName())) {
            r.setName(dto.getName());
        }
        if (StringUtils.hasText(dto.getDescription())) {
            r.setDescription(dto.getDescription());
        }
        if (dto.getTotalSeats() != null) {
            r.setTotalSeats(dto.getTotalSeats());
        }
        if (dto.getFacilities() != null) {
            r.setFacilities(toJson(dto.getFacilities()));
        }
        if (dto.getCampus() != null) {
            r.setCampus(dto.getCampus());
        }
        if (dto.getBuilding() != null) {
            r.setBuilding(dto.getBuilding());
        }
        if (dto.getFloor() != null) {
            r.setFloor(dto.getFloor());
        }
        if (dto.getStatus() != null) {
            r.setStatus(dto.getStatus());
        }

        roomMapper.updateById(r);

        // 使缓存失效
        String cacheKey = CACHE_ROOM_DETAIL + id;
        redissonClient.getBucket(cacheKey).delete();

        log.info("自习室更新成功：{}（ID={}）", r.getName(), r.getId());
        return toDTO(r);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRoomStatus(Long id, Integer status) {
        if (status == null || (status != 1 && status != 2 && status != 3)) {
            throw new BusinessException(4007, "无效的状态值，仅支持 1-开放 2-关闭 3-维护中");
        }

        StudyRoom r = roomMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(4000, "自习室不存在");
        }

        r.setStatus(status);
        roomMapper.updateById(r);

        // 状态变更后使缓存失效
        String cacheKey = CACHE_ROOM_DETAIL + id;
        redissonClient.getBucket(cacheKey).delete();

        log.info("自习室 {}（ID={}）状态变更为 {}", r.getName(), r.getId(), status);
    }

    // ==================== 内部方法 ====================

    /**
     * 将 StudyRoom 实体转换为 StudyRoomDTO
     */
    private StudyRoomDTO toDTO(StudyRoom r) {
        return StudyRoomDTO.builder()
                .id(r.getId())
                .name(r.getName())
                .campus(r.getCampus())
                .building(r.getBuilding())
                .floor(r.getFloor())
                .totalSeats(r.getTotalSeats())
                .availableSeats(r.getAvailableSeats())
                .status(r.getStatus())
                .facilities(parseFacilities(r.getFacilities()))
                .description(r.getDescription())
                .longitude(r.getLongitude())
                .latitude(r.getLatitude())
                .occupancyRate(r.getOccupancyRate())
                .build();
    }

    /**
     * 将 Seat 实体转换为 SeatDTO
     */
    private SeatDTO toSeatDTO(Seat s) {
        return SeatDTO.builder()
                .id(s.getId())
                .roomId(s.getRoomId())
                .seatNumber(s.getSeatNumber())
                .seatRow(s.getSeatRow())
                .seatColumn(s.getSeatColumn())
                .status(s.getStatus())
                .qrCode(s.getQrCode())
                .label(s.getLabel())
                .build();
    }

    /**
     * 对象转 JSON 字符串
     */
    private String toJson(Object obj) {
        try {
            return obj != null ? objectMapper.writeValueAsString(obj) : "[]";
        } catch (Exception e) {
            log.error("JSON 序列化失败：{}", e.getMessage());
            return "[]";
        }
    }

    /**
     * JSON 字符串转设施列表
     */
    private List<String> parseFacilities(String facilitiesJson) {
        try {
            if (facilitiesJson == null || facilitiesJson.isBlank()) {
                return Collections.emptyList();
            }
            return objectMapper.readValue(facilitiesJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.error("JSON 解析失败：{}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 检查自习室是否拥有所有要求的设施
     *
     * @param facilitiesJson  自习室设施 JSON 字符串
     * @param requiredFacilities 要求的设施列表
     * @return true-满足所有设施要求
     */
    private boolean hasAllFacilities(String facilitiesJson, List<String> requiredFacilities) {
        if (requiredFacilities == null || requiredFacilities.isEmpty()) {
            return true;
        }
        List<String> roomFacilities = parseFacilities(facilitiesJson);
        return roomFacilities.containsAll(requiredFacilities);
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRoom(Long id) {
        if (roomMapper.selectById(id) == null) {
            throw new BusinessException(4000, "自习室不存在");
        }
        seatMapper.deleteByRoomId(id);
        roomMapper.deleteById(id);
        redissonClient.getBucket(CACHE_ROOM_DETAIL + id).delete();
        log.info("自习室已删除：ID={}", id);
    }
}
