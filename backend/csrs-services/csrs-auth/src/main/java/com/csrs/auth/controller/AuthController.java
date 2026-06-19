package com.csrs.auth.controller;

import com.csrs.auth.dto.LoginDTO;
import com.csrs.auth.dto.LoginResultDTO;
import com.csrs.auth.dto.RegisterDTO;
import com.csrs.auth.service.AuthService;
import com.csrs.common.core.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器 — 提供用户登录、注册、Token 刷新、登出和 Token 校验等 REST 接口
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Tag(name = "认证管理", description = "用户登录、注册、Token 管理相关接口")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ==================== 登录 ====================

    /**
     * 用户登录
     *
     * <p>验证学号和密码，成功返回 JWT AccessToken 和 RefreshToken。
     * 客户端后续请求需在 Authorization 头中携带 "Bearer {accessToken}"。</p>
     */
    @Operation(summary = "用户登录", description = "验证学号密码，返回 AccessToken 和 RefreshToken")
    @PostMapping("/login")
    public R<LoginResultDTO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    // ==================== 注册 ====================

    /**
     * 用户注册
     *
     * <p>创建新用户账号，注册成功后自动登录并返回令牌。
     * 默认注册角色为"学生"，信用分初始值 100。</p>
     */
    @Operation(summary = "用户注册", description = "创建新账号，注册成功自动登录返回令牌")
    @PostMapping("/register")
    public R<LoginResultDTO> register(@Valid @RequestBody RegisterDTO dto) {
        return R.ok(authService.register(dto));
    }

    // ==================== Token 刷新 ====================

    /**
     * 刷新 Token
     *
     * <p>使用有效的 RefreshToken 换发新的 AccessToken。
     * RefreshToken 存储在 Redis 中，有效期为 7 天。</p>
     */
    @Operation(summary = "刷新Token", description = "使用 RefreshToken 换取新的 AccessToken")
    @PostMapping("/refresh")
    public R<LoginResultDTO> refreshToken(
            @Parameter(description = "已签发的 RefreshToken", required = true)
            @RequestParam String refreshToken) {
        return R.ok(authService.refreshToken(refreshToken));
    }

    // ==================== 登出 ====================

    /**
     * 用户登出
     *
     * <p>使指定用户的 RefreshToken 失效，客户端应同时清除本地存储的 Token。
     * 登出后需重新登录才能获取新的 Token。</p>
     */
    @Operation(summary = "用户登出", description = "使 RefreshToken 失效，需要重新登录")
    @PostMapping("/logout")
    public R<Void> logout(
            @Parameter(description = "要登出的用户 ID", required = true)
            @RequestParam Long userId) {
        authService.logout(userId);
        return R.ok();
    }

    // ==================== Token 校验 ====================

    /**
     * 校验 AccessToken 有效性
     *
     * <p>供网关或其他微服务调用，验证当前请求的 Token 是否有效。</p>
     */
    @Operation(summary = "验证Token", description = "供网关调用，校验 AccessToken 是否有效")
    @GetMapping("/validate")
    public R<Boolean> validate(
            @Parameter(description = "Authorization 头（Bearer xxx）", required = true)
            @RequestHeader("Authorization") String token) {
        return R.ok(authService.validate(token));
    }
}
