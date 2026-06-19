package com.csrs.ai.dto;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
@Data
public class RecommendRequestDTO {
    private Long userId; private BigDecimal latitude; private BigDecimal longitude;
    private LocalDate date; private LocalTime startTime; private LocalTime endTime;
    private String preferredFacilities;
}