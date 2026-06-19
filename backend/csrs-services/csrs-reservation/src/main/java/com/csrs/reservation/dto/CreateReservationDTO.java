package com.csrs.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "创建预约请求")
public class CreateReservationDTO {
    @NotNull private Long userId;
    @NotNull private Long roomId;
    @NotNull private Long seatId;
    @NotNull private LocalDate date;
    @NotNull private LocalTime startTime;
    @NotNull private LocalTime endTime;
}
