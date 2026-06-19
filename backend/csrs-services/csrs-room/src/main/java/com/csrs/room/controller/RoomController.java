package com.csrs.room.controller;

import com.csrs.common.core.result.R;
import com.csrs.room.dto.RoomSearchDTO;
import com.csrs.room.dto.SeatDTO;
import com.csrs.room.dto.StudyRoomDTO;
import com.csrs.room.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 自习室管理控制器 — 提供自习室列表、详情、座位查询、搜索和后台管理接口
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Tag(name = "自习室管理", description = "自习室查询、搜索、座位管理相关接口")
@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    // ==================== 查询 ====================

    /**
     * 自习室列表
     */
    @Operation(summary = "自习室列表", description = "分页查询开放的自习室，支持校区、楼栋、关键词筛选")
    @GetMapping
    public R<?> list(
            @Parameter(description = "校区名称") @RequestParam(required = false) String campus,
            @Parameter(description = "楼栋名称") @RequestParam(required = false) String building,
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "12") int size) {
        return R.ok(roomService.listRooms(campus, building, keyword, page, size));
    }

    /**
     * 自习室详情
     */
    @Operation(summary = "自习室详情", description = "获取指定自习室的详细信息（含可用座位数和设施列表）")
    @GetMapping("/{id}")
    public R<StudyRoomDTO> detail(
            @Parameter(description = "自习室ID", required = true) @PathVariable Long id) {
        return R.ok(roomService.getRoomDetail(id));
    }

    /**
     * 获取座位列表
     */
    @Operation(summary = "获取座位列表", description = "查询指定自习室内所有座位的状态信息")
    @GetMapping("/{roomId}/seats")
    public R<List<SeatDTO>> seats(
            @Parameter(description = "自习室ID", required = true) @PathVariable Long roomId) {
        return R.ok(roomService.getSeatsByRoom(roomId));
    }

    // ==================== 高级搜索 ====================

    /**
     * 搜索可预约自习室
     *
     * <p>支持按校区、楼栋、日期、时段、设施等多维度条件筛选。
     * 返回在指定时段内至少有一个空闲座位的自习室列表。</p>
     */
    @Operation(summary = "搜索可预约自习室", description = "根据校区、日期、时段、设施等条件搜索可预约的自习室")
    @PostMapping("/search")
    public R<List<StudyRoomDTO>> search(
            @Valid @RequestBody RoomSearchDTO searchDTO) {
        return R.ok(roomService.searchAvailableRooms(searchDTO));
    }

    // ==================== 管理操作 ====================

    /**
     * 创建自习室（管理员）
     */
    @Operation(summary = "创建自习室（管理员）", description = "新增一个自习室，默认状态为开放")
    @PostMapping
    public R<StudyRoomDTO> create(@Valid @RequestBody StudyRoomDTO dto) {
        return R.ok(roomService.createRoom(dto));
    }

    /**
     * 更新自习室（管理员）
     */
    @Operation(summary = "更新自习室（管理员）", description = "修改自习室的名称、描述、座位数、设施等信息")
    @PutMapping("/{id}")
    public R<StudyRoomDTO> update(
            @Parameter(description = "自习室ID", required = true) @PathVariable Long id,
            @RequestBody StudyRoomDTO dto) {
        return R.ok(roomService.updateRoom(id, dto));
    }

    /**
     * 修改自习室状态（管理员）
     */
    @Operation(summary = "修改自习室状态（管理员）", description = "开放/关闭/维护指定自习室")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(
            @Parameter(description = "自习室ID", required = true) @PathVariable Long id,
            @Parameter(description = "状态（1开放/2关闭/3维护中）", required = true) @RequestParam Integer status) {
        roomService.updateRoomStatus(id, status);
        return R.ok();
    }

    /**
     * 删除自习室（管理员）
     */
    @Operation(summary = "删除自习室（管理员）", description = "删除指定自习室及其所有座位")
    @DeleteMapping("/{id}")
    public R<Void> deleteRoom(
            @Parameter(description = "自习室ID", required = true) @PathVariable Long id) {
        roomService.deleteRoom(id);
        return R.ok();
    }
}
