package com.csrs.auth.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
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
    private Integer role;
    private Integer status;
    private Integer creditScore;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
