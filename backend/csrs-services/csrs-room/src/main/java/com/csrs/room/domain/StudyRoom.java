package com.csrs.room.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 自习室实体 — 自习室限界上下文聚合根
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("study_room")
public class StudyRoom {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String campus;
    private String building;
    private Integer floor;
    private Integer totalSeats;
    private Integer availableSeats;

    /** 状态: 1开放 2关闭 3维护中 */
    private Integer status;

    /** 设施列表JSON: ["WIFI","AC","POWER"] */
    private String facilities;
    private String description;
    private BigDecimal longitude;
    private BigDecimal latitude;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public boolean isOpen() {
        return this.status == 1;
    }

    public double getOccupancyRate() {
        if (totalSeats == 0) return 0;
        return 1.0 * (totalSeats - availableSeats) / totalSeats;
    }
}
