package com.csrs.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户信息更新 DTO — 仅包含允许用户自行修改的字段，所有字段均为可选
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Schema(description = "用户信息更新请求参数")
public class UpdateUserDTO {

    /** 真实姓名 */
    @Size(max = 50, message = "姓名长度不能超过50位")
    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    /** 手机号 */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号（11位）", example = "13800138000")
    private String phone;

    /** 电子邮箱 */
    @Size(max = 100, message = "邮箱长度不能超过100位")
    @Schema(description = "电子邮箱", example = "zhangsan@example.com")
    private String email;

    /** 院系/部门 */
    @Size(max = 100, message = "院系长度不能超过100位")
    @Schema(description = "院系/部门", example = "计算机科学与技术学院")
    private String department;

    /** 班级 */
    @Size(max = 50, message = "班级长度不能超过50位")
    @Schema(description = "班级", example = "计科2401")
    private String className;
}
