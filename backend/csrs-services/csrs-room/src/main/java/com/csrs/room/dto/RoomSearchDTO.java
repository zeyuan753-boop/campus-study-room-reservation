package com.csrs.room.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * 自习室搜索请求 DTO — 包含多维度筛选条件，用于搜索可预约的自习室
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Schema(description = "自习室搜索请求参数")
public class RoomSearchDTO {

    /** 所属校区（精确匹配） */
    @Schema(description = "校区名称", example = "校本部")
    private String campus;

    /** 所属楼栋（精确匹配） */
    @Schema(description = "楼栋名称", example = "图书馆")
    private String building;

    /** 预约日期（必填，搜索当天及之后可预约的座位） */
    @Schema(description = "预约日期", example = "2026-06-15")
    private LocalDate date;

    /** 期望开始时间 */
    @Schema(description = "期望开始时间", example = "09:00")
    private LocalTime startTime;

    /** 期望结束时间 */
    @Schema(description = "期望结束时间", example = "11:00")
    private LocalTime endTime;

    /** 设施筛选（需全部满足，如 ["WIFI", "AC"]） */
    @Schema(description = "需要的设施列表", example = "[\"WIFI\", \"AC\"]")
    private List<String> facilities;

    /** 搜索关键词（模糊匹配名称） */
    @Schema(description = "搜索关键词", example = "图书馆")
    private String keyword;

    /** 最低空闲座位数要求 */
    @Schema(description = "最少空闲座位数", example = "2")
    private Integer minAvailableSeats;
}
