package com.csrs.attendance.dto;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder
public class AttendanceDTO {
    private Long id; private Long reservationId; private Long userId; private Long seatId;
    private Integer status; private LocalDateTime checkInTime; private LocalDateTime checkOutTime;
    private BigDecimal checkInLatitude; private BigDecimal checkInLongitude;
    private Integer actualDuration; private Integer isLate; private Integer isEarlyLeave;
    private LocalDateTime createdAt;
}
