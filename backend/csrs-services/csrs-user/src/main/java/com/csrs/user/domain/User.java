package com.csrs.user.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户实体 — 用户限界上下文聚合根
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentId;
    private String username;
    private String passwordHash;
    private String realName;
    private String phone;
    private String email;
    private String department;
    private String className;

    /** 角色: 1学生 2自习室管理员 3系统管理员 */
    private Integer role;

    /** 状态: 1启用 0禁用 2冻结 */
    private Integer status;

    /** 信用分 */
    private Integer creditScore;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    // === 领域行为 ===

    public boolean isActive() {
        return this.status == 1;
    }

    public boolean canReserve() {
        return this.creditScore >= 60 && isActive();
    }

    public void deductCredit(int points) {
        this.creditScore = Math.max(0, Math.min(100, this.creditScore - points));
        if (this.creditScore < 60) {
            this.status = 2; // 冻结
        }
    }

    public void addCredit(int points) {
        this.creditScore = Math.min(100, this.creditScore + points);
    }
}
