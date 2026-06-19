package com.csrs.room.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.room.dto.RoomSearchDTO;
import com.csrs.room.dto.SeatDTO;
import com.csrs.room.dto.StudyRoomDTO;

import java.util.List;

/**
 * 自习室服务接口 — 提供自习室及座位的查询、搜索和管理能力
 *
 * @author CSRS Team
 * @since 1.0.0
 */
public interface RoomService {

    /**
     * 分页列出开放的自习室
     *
     * @param campus   校区筛选（可选）
     * @param building 楼栋筛选（可选）
     * @param keyword  关键词搜索（可选）
     * @param page     页码
     * @param size     每页记录数
     * @return 分页结果
     */
    Page<StudyRoomDTO> listRooms(String campus, String building, String keyword, int page, int size);

    /**
     * 获取自习室详情（含当前可用座位数）
     *
     * @param id 自习室 ID
     * @return 自习室详细信息
     */
    StudyRoomDTO getRoomDetail(Long id);

    /**
     * 获取指定自习室的所有座位
     *
     * @param roomId 自习室 ID
     * @return 座位列表（含状态信息）
     */
    List<SeatDTO> getSeatsByRoom(Long roomId);

    /**
     * 根据多维度条件搜索可预约的自习室
     *
     * @param searchDTO 搜索条件（校区、楼栋、日期、时段、设施等）
     * @return 匹配的自习室列表
     */
    List<StudyRoomDTO> searchAvailableRooms(RoomSearchDTO searchDTO);

    /**
     * 创建自习室（管理员功能）
     *
     * @param dto 自习室信息
     * @return 创建后的自习室
     */
    StudyRoomDTO createRoom(StudyRoomDTO dto);

    /**
     * 更新自习室信息（管理员功能）
     *
     * @param id  自习室 ID
     * @param dto 待更新的信息
     * @return 更新后的自习室
     */
    StudyRoomDTO updateRoom(Long id, StudyRoomDTO dto);

    /**
     * 修改自习室开放状态
     *
     * @param id     自习室 ID
     * @param status 目标状态（1-开放 2-关闭 3-维护中）
     */
    void updateRoomStatus(Long id, Integer status);

    void deleteRoom(Long id);
}
