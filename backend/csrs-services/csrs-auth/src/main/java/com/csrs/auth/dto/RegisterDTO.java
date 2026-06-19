package com.csrs.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求 DTO — 用户自主注册时提交的信息
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Schema(description = "用户注册请求参数")
public class RegisterDTO {

    /** 学号/工号，系统内唯一标识，最长 20 位 */
    @NotBlank(message = "学号不能为空")
    @Size(max = 20, message = "学号长度不能超过20位")
    @Schema(description = "学号/工号", example = "20240001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String studentId;

    /** 用户名，用于登录展示，最长 50 位 */
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过50位")
    @Schema(description = "用户名", example = "zhangsan", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    /** 明文密码，后端使用 BCrypt 加密后存储 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度需在6-20位之间")
    @Schema(description = "登录密码（6-20位）", example = "pass123", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    /** 真实姓名 */
    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过50位")
    @Schema(description = "真实姓名", example = "张三", requiredMode = Schema.RequiredMode.REQUIRED)
    private String realName;

    /** 手机号，11 位中国大陆手机号码 */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @Schema(description = "手机号（11位）", example = "13800138000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    /** 院系/部门，选填 */
    @Size(max = 100, message = "院系长度不能超过100位")
    @Schema(description = "院系/部门", example = "计算机科学与技术学院")
    private String department;

    /** 班级，选填 */
    @Size(max = 50, message = "班级长度不能超过50位")
    @Schema(description = "班级", example = "计科2401")
    private String className;

    /** 电子邮箱，选填 */
    @Schema(description = "电子邮箱", example = "zhangsan@example.com")
    @Size(max = 100, message = "邮箱长度不能超过100位")
    private String email;
}
