package com.csrs.room.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 自习室响应 DTO — 返回给前端的自习室信息
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "自习室信息响应")
public class StudyRoomDTO {

    @Schema(description = "自习室ID", example = "1")
    private Long id;

    @Schema(description = "自习室名称", example = "图书馆A区自习室")
    private String name;

    @Schema(description = "所属校区", example = "校本部")
    private String campus;

    @Schema(description = "所属楼栋", example = "图书馆")
    private String building;

    @Schema(description = "所在楼层", example = "3")
    private Integer floor;

    @Schema(description = "总座位数", example = "60")
    private Integer totalSeats;

    @Schema(description = "当前可用座位数", example = "45")
    private Integer availableSeats;

    @Schema(description = "状态（1开放/2关闭/3维护中）", example = "1")
    private Integer status;

    @Schema(description = "设施列表", example = "[\"WIFI\", \"AC\", \"POWER\"]")
    private List<String> facilities;

    @Schema(description = "自习室描述", example = "安静明亮，配备空调和免费WiFi")
    private String description;

    @Schema(description = "经度", example = "116.397428")
    private BigDecimal longitude;

    @Schema(description = "纬度", example = "39.909230")
    private BigDecimal latitude;

    @Schema(description = "座位利用率（百分比）", example = "25.0")
    private Double occupancyRate;
}
