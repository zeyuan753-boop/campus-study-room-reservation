package com.csrs.attendance.dto;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class CheckInDTO {
    @NotNull private Long reservationId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String deviceInfo;
}
