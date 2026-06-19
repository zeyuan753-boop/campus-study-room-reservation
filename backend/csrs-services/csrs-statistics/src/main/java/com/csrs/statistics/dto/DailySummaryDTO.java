package com.csrs.statistics.dto;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @Builder
public class DailySummaryDTO {
    private LocalDate statDate; private String statScope; private Long scopeId;
    private Integer totalReservations; private Integer totalCheckins; private Integer totalNoshows;
    private BigDecimal avgOccupancyRate; private Integer peakHour;
}