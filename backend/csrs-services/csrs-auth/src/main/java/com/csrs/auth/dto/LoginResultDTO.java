package com.csrs.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应 DTO — 认证成功后返回的用户信息及令牌
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录响应结果")
public class LoginResultDTO {

    /** 用户主键 ID */
    @Schema(description = "用户ID", example = "1")
    private Long userId;

    /** 学号/工号 */
    @Schema(description = "学号/工号", example = "20240001")
    private String studentId;

    /** 用户名 */
    @Schema(description = "用户名", example = "zhangsan")
    private String username;

    /** 真实姓名 */
    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    /** 角色编码（1-学生 2-自习室管理员 3-系统管理员） */
    @Schema(description = "角色编码", example = "1")
    private Integer role;

    /** 角色名称 */
    @Schema(description = "角色名称", example = "STUDENT")
    private String roleName;

    /** JWT 访问令牌，客户端后续请求需在 Authorization 头中携带 */
    @Schema(description = "JWT访问令牌（Access Token）")
    private String accessToken;

    /** 刷新令牌，用于 AccessToken 过期后换发新令牌 */
    @Schema(description = "刷新令牌（Refresh Token）")
    private String refreshToken;

    /** AccessToken 有效期，单位秒 */
    @Schema(description = "AccessToken 有效期（秒）", example = "7200")
    private Long expiresIn;
}
