package com.csrs.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csrs.auth.domain.User;
import com.csrs.auth.dto.LoginDTO;
import com.csrs.auth.dto.LoginResultDTO;
import com.csrs.auth.dto.RegisterDTO;
import com.csrs.auth.repository.UserMapper;
import com.csrs.auth.service.AuthService;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.common.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public LoginResultDTO login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getStudentId, dto.getStudentId()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(4000, "学号或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(4001, "账号已被禁用");
        }
        return buildResult(user);
    }

    @Override
    @Transactional
    public LoginResultDTO register(RegisterDTO dto) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getStudentId, dto.getStudentId())) > 0) {
            throw new BusinessException(4002, "该学号已注册");
        }
        User user = new User();
        user.setStudentId(dto.getStudentId());
        user.setUsername(dto.getUsername());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setDepartment(dto.getDepartment());
        user.setClassName(dto.getClassName());
        user.setRole(1);
        user.setStatus(1);
        user.setCreditScore(100);
        userMapper.insert(user);
        return buildResult(user);
    }

    @Override
    public LoginResultDTO refreshToken(String refreshToken) {
        if (!jwtUtil.validateToken(refreshToken))
            throw new BusinessException(4003, "refreshToken无效");
        User user = userMapper.selectById(jwtUtil.getUserId(refreshToken));
        if (user == null) throw new BusinessException(4004, "用户不存在");
        return buildResult(user);
    }

    @Override
    public void logout(Long userId) {}

    @Override
    public boolean validate(String token) {
        if (token != null && token.startsWith("Bearer "))
            token = token.substring(7);
        return jwtUtil.validateToken(token);
    }

    private LoginResultDTO buildResult(User user) {
        String roleName = switch (user.getRole()) {
            case 2 -> "ROOM_ADMIN";
            case 3 -> "SYSTEM_ADMIN";
            default -> "STUDENT";
        };
        return LoginResultDTO.builder()
            .userId(user.getId()).username(user.getUsername()).realName(user.getRealName())
            .role(user.getRole()).roleName(roleName)
            .accessToken(jwtUtil.generateToken(user.getId(), roleName, "ACCESS"))
            .refreshToken(jwtUtil.generateToken(user.getId(), roleName, "REFRESH"))
            .expiresIn(7200L).build();
    }
}
