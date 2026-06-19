package com.csrs.user.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 信用积分变动记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("credit_log")
public class CreditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 变动分值（正数加分，负数扣分） */
    private Integer changeAmount;

    /** 变动原因 */
    private String reason;

    /** 关联类型（VIOLATION/APPEAL等） */
    private String relatedType;

    /** 关联ID */
    private Long relatedId;

    /** 变动前分数 */
    private Integer beforeScore;

    /** 变动后分数 */
    private Integer afterScore;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
