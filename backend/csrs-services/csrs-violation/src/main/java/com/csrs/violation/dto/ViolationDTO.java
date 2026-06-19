package com.csrs.violation.dto;
import lombok.Builder; import lombok.Data;
import java.time.LocalDateTime;
@Data @Builder
public class ViolationDTO {
    // 违规基本信息
    private Long id;
    private Long userId;
    private Long reservationId;

    // 用户信息（join sys_user）
    private String userName;
    private String studentNo;

    // 自习室信息（join study_room via reservation）
    private String roomName;
    private Long roomId;
    private Long seatId;

    // 违规详情
    private String violationType;
    private String source;
    private String description;
    private Integer creditDeduction;

    // 前端兼容字段
    /** @deprecated 前端使用 deductedScore，此字段仅为兼容 */
    private Integer deductedScore;

    /** @deprecated 前端使用 discoverySource，此字段仅为兼容 */
    private String discoverySource;

    // 状态与审核
    private Integer status;
    private Long aiAnomalyId;
    private String reviewComment;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;

    // 时间
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
