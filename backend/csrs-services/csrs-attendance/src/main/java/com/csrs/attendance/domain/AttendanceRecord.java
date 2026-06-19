package com.csrs.attendance.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("attendance_record")
public class AttendanceRecord {
    @TableId(type = IdType.AUTO) private Long id;
    private Long reservationId;
    private Long userId;
    private Long seatId;
    private Integer status; // 0待签到 1已签到 2已完成 3NoShow
    private LocalDateTime checkInTime;
    private BigDecimal checkInLatitude;
    private BigDecimal checkInLongitude;
    private String checkInDevice;
    private String checkInIp;
    private LocalDateTime checkOutTime;
    private BigDecimal checkOutLatitude;
    private BigDecimal checkOutLongitude;
    private Integer actualDuration;
    private Integer isLate; // 0否 1是
    private Integer isEarlyLeave; // 0否 1是
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;

    public void checkIn(LocalDateTime time, BigDecimal lat, BigDecimal lng, String device) {
        this.status = 1; this.checkInTime = time;
        this.checkInLatitude = lat; this.checkInLongitude = lng;
        this.checkInDevice = device;
    }
    public void checkOut(LocalDateTime time, BigDecimal lat, BigDecimal lng) {
        this.status = 2; this.checkOutTime = time;
        this.checkOutLatitude = lat; this.checkOutLongitude = lng;
        if (checkInTime != null) this.actualDuration = (int) java.time.Duration.between(checkInTime, time).toMinutes();
    }
    public void markNoShow() { this.status = 3; }
}
