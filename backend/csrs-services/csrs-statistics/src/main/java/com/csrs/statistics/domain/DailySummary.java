package com.csrs.statistics.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @TableName("stat_daily_summary")
public class DailySummary {
    @TableId(type = IdType.AUTO) private Long id;
    private LocalDate statDate; private String statScope; private Long scopeId;
    private Integer totalReservations; private Integer totalCheckins;
    private Integer totalNoshows; private BigDecimal avgOccupancyRate;
    private Integer peakHour; private Long peakRoomId;
    private Integer totalViolations;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}