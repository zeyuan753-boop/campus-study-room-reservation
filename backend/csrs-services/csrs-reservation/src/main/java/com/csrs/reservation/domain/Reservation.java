package com.csrs.reservation.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 预约实体 — 预约限界上下文聚合根
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("reservation")
public class Reservation {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 自习室ID */
    private Long roomId;

    /** 座位ID */
    private Long seatId;

    /** 预约日期 */
    private LocalDate reservationDate;

    /** 预约开始时间 */
    private LocalTime startTime;

    /** 预约结束时间 */
    private LocalTime endTime;

    /**
     * 预约状态
     * 0-待签到  1-已签到  2-已完成  3-已取消  4-NoShow
     */
    private Integer status;

    /** 实际签到时间 */
    private LocalDateTime actualStartTime;

    /** 实际签退时间 */
    private LocalDateTime actualEndTime;

    /** 取消时间 */
    private LocalDateTime cancelTime;

    /** 取消原因 */
    private String cancelReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    // === 领域行为 ===

    /**
     * 检查是否在签到窗口期内（预约开始时间前后15分钟）
     */
    public boolean isInCheckinWindow(LocalDateTime now) {
        LocalTime checkinStart = startTime.minusMinutes(15);
        LocalTime checkinEnd = startTime.plusMinutes(15);
        LocalTime nowTime = now.toLocalTime();
        return !nowTime.isBefore(checkinStart) && !nowTime.isAfter(checkinEnd);
    }

    /**
     * 检查是否迟到（签到时间在开始后5-15分钟）
     */
    public boolean isLate(LocalDateTime checkinTime) {
        LocalTime lateStart = startTime.plusMinutes(5);
        LocalTime lateEnd = startTime.plusMinutes(15);
        LocalTime actualTime = checkinTime.toLocalTime();
        // actualTime >= lateStart AND actualTime <= lateEnd
        return !actualTime.isBefore(lateStart) && !actualTime.isAfter(lateEnd);
    }

    /**
     * 取消预约
     */
    public void cancel(String reason) {
        if (this.status != 0) {
            throw new IllegalStateException("只有待签到状态的预约可以取消");
        }
        this.status = 3;
        this.cancelTime = LocalDateTime.now();
        this.cancelReason = reason;
    }

    /**
     * 签到
     */
    public void checkIn() {
        if (this.status != 0) {
            throw new IllegalStateException("只有待签到状态的预约可以签到");
        }
        this.status = 1;
        this.actualStartTime = LocalDateTime.now();
    }

    /**
     * 签退
     */
    public void checkOut() {
        if (this.status != 1) {
            throw new IllegalStateException("只有已签到状态的预约可以签退");
        }
        this.status = 2;
        this.actualEndTime = LocalDateTime.now();
    }

    /**
     * 标记NoShow
     */
    public void markNoShow() {
        if (this.status != 0) {
            throw new IllegalStateException("只有待签到状态的预约可以标记NoShow");
        }
        this.status = 4;
    }

    /**
     * 计算使用时长（分钟）
     */
    public long getUsageMinutes() {
        if (actualStartTime == null || actualEndTime == null) return 0;
        return java.time.Duration.between(actualStartTime, actualEndTime).toMinutes();
    }

    /**
     * 获取预计使用时长（分钟）
     */
    public long getPlannedMinutes() {
        return java.time.Duration.between(startTime, endTime).toMinutes();
    }

    /**
     * 判断是否早退（提前30分钟以上签退）
     */
    public boolean isEarlyLeave() {
        if (actualEndTime == null) return false;
        LocalTime earlyThreshold = endTime.minusMinutes(30);
        return actualEndTime.toLocalTime().isBefore(earlyThreshold);
    }
}
