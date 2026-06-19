package com.csrs.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户响应 DTO — 返回给前端的用户信息
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户信息响应")
public class UserDTO {

    @Schema(description = "用户ID", example = "1")
    private Long id;

    @Schema(description = "学号/工号", example = "20240001")
    private String studentId;

    @Schema(description = "用户名", example = "zhangsan")
    private String username;

    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "电子邮箱", example = "zhangsan@example.com")
    private String email;

    @Schema(description = "院系/部门", example = "计算机科学与技术学院")
    private String department;

    @Schema(description = "班级", example = "计科2401")
    private String className;

    @Schema(description = "角色编码（1学生/2自习室管理员/3系统管理员）", example = "1")
    private Integer role;

    @Schema(description = "状态（1启用/0禁用/2冻结）", example = "1")
    private Integer status;

    @Schema(description = "信用分", example = "100")
    private Integer creditScore;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
