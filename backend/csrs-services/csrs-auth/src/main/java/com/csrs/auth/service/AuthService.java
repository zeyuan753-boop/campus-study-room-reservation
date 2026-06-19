package com.csrs.auth.service;

import com.csrs.auth.dto.LoginDTO;
import com.csrs.auth.dto.LoginResultDTO;
import com.csrs.auth.dto.RegisterDTO;

/**
 * 认证服务接口 — 提供用户登录、注册、Token 刷新和登出能力
 *
 * @author CSRS Team
 * @since 1.0.0
 */
public interface AuthService {

    /**
     * 用户登录 — 验证学号和密码，返回 AccessToken + RefreshToken
     *
     * @param dto 登录请求（studentId + password）
     * @return 登录结果（用户信息 + 令牌）
     */
    LoginResultDTO login(LoginDTO dto);

    /**
     * 用户注册 — 创建新用户账号并自动登录
     *
     * @param dto 注册信息（studentId + username + password + realName + phone 等）
     * @return 注册并登录后的令牌信息
     */
    LoginResultDTO register(RegisterDTO dto);

    /**
     * Token 刷新 — 使用有效的 RefreshToken 换发新的 AccessToken
     *
     * @param refreshToken 已签发的 RefreshToken
     * @return 新的登录结果（包含新 AccessToken，RefreshToken 不变）
     */
    LoginResultDTO refreshToken(String refreshToken);

    /**
     * 用户登出 — 使该用户的所有 RefreshToken 失效
     *
     * @param userId 要登出的用户 ID
     */
    void logout(Long userId);

    /**
     * 校验 JWT AccessToken 是否有效
     *
     * @param token Authorization 头中的 Bearer Token
     * @return true-有效 false-无效或已过期
     */
    boolean validate(String token);
}
