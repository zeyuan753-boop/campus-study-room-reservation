package com.csrs.room.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 座位实体 — 自习室限界上下文中的座位子实体
 *
 * <p>每个自习室包含多个座位，座位是预约的最小粒度单位。</p>
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("seat")
public class Seat {

    /** 主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属自习室 ID（外键关联 study_room.id） */
    private Long roomId;

    /** 座位编号，如 "A-3-05"，在同一自习室内唯一 */
    private String seatNumber;

    /** 座位所在排号 */
    private Integer seatRow;

    /** 座位所在列号 */
    private Integer seatColumn;

    /**
     * 座位状态
     * <ul>
     *   <li>1 — 空闲（可预约）</li>
     *   <li>2 — 已预约（已被预约但尚未签到）</li>
     *   <li>3 — 使用中（已签到正在使用）</li>
     *   <li>4 — 维护（维护中不可用）</li>
     * </ul>
     */
    private Integer status;

    /** 座位唯一二维码签名，用于扫码签到签退 */
    private String qrCode;

    /** 创建时间（自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（自动填充） */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    // ==================== 领域行为 ====================

    /** 检查座位是否空闲可用 */
    public boolean isAvailable() {
        return this.status != null && this.status == 1;
    }

    /** 检查座位是否处于维护状态 */
    public boolean isInMaintenance() {
        return this.status != null && this.status == 4;
    }

    /** 标记座位为已预约状态 */
    public void markReserved() {
        if (this.status != 1) {
            throw new IllegalStateException("只有空闲状态的座位可以被预约");
        }
        this.status = 2;
    }

    /** 标记座位为空闲状态 */
    public void markAvailable() {
        this.status = 1;
    }

    /** 标记座位为维护状态 */
    public void markMaintenance() {
        this.status = 4;
    }

    /** 座位标识字符串（楼层-排-列） */
    public String getLabel() {
        return seatRow + "排" + seatColumn + "座";
    }
}
