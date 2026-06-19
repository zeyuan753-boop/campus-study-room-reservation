package com.csrs.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.user.domain.CreditLog;
import com.csrs.user.domain.User;
import com.csrs.user.dto.UpdateUserDTO;
import com.csrs.user.dto.UserDTO;
import com.csrs.user.repository.CreditLogMapper;
import com.csrs.user.repository.UserMapper;
import com.csrs.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户服务实现 — 提供用户信息的增删改查及状态管理
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final CreditLogMapper creditLogMapper;

    // ==================== 查询 ====================

    @Override
    public UserDTO getById(Long id) {
        User u = userMapper.selectById(id);
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }
        return toDTO(u);
    }

    @Override
    public UserDTO getByStudentId(String studentId) {
        User u = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getStudentId, studentId));
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }
        return toDTO(u);
    }

    @Override
    public Page<UserDTO> listUsers(int page, int size, String keyword, Integer status, Integer role) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        // 关键词搜索：模糊匹配学号、姓名、用户名
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(User::getStudentId, keyword)
                    .or()
                    .like(User::getRealName, keyword)
                    .or()
                    .like(User::getUsername, keyword));
        }

        // 状态筛选
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }

        // 角色筛选
        if (role != null) {
            wrapper.eq(User::getRole, role);
        }

        wrapper.orderByDesc(User::getCreatedAt);

        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        return (Page<UserDTO>) result.convert(this::toDTO);
    }

    // ==================== 更新 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserDTO updateProfile(Long id, UpdateUserDTO dto) {
        User u = userMapper.selectById(id);
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }

        // 仅更新非 null 的字段
        if (StringUtils.hasText(dto.getRealName())) {
            u.setRealName(dto.getRealName());
        }
        if (StringUtils.hasText(dto.getPhone())) {
            // 校验手机号是否已被其他用户使用
            User existByPhone = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .eq(User::getPhone, dto.getPhone())
                    .ne(User::getId, id));
            if (existByPhone != null) {
                throw new BusinessException(4002, "该手机号已被其他用户使用");
            }
            u.setPhone(dto.getPhone());
        }
        if (dto.getEmail() != null) {
            u.setEmail(dto.getEmail());
        }
        if (StringUtils.hasText(dto.getDepartment())) {
            u.setDepartment(dto.getDepartment());
        }
        if (StringUtils.hasText(dto.getClassName())) {
            u.setClassName(dto.getClassName());
        }

        userMapper.updateById(u);
        log.info("用户 {}（ID={}）更新了个人资料", u.getUsername(), u.getId());
        return toDTO(u);
    }

    // ==================== 状态管理 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw new BusinessException(4007, "无效的状态值，仅支持 0-禁用 1-启用 2-冻结");
        }

        User u = userMapper.selectById(id);
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }

        String oldStatus = statusName(u.getStatus());
        u.setStatus(status);
        userMapper.updateById(u);
        log.info("用户 {}（ID={}）状态由 {} 变更为 {}", u.getUsername(), u.getId(),
                oldStatus, statusName(status));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeRole(Long id, Integer role) {
        if (role == null || role < 1 || role > 3) {
            throw new BusinessException(4007, "无效的角色值，仅支持 1-学生 2-管理员 3-超级管理员");
        }

        User u = userMapper.selectById(id);
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }

        log.info("用户 {}（ID={}）角色变更为 {}", u.getUsername(), u.getId(), role);
        u.setRole(role);
        userMapper.updateById(u);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductCredit(Long userId, int points, String reason, String relatedType, Long relatedId) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BusinessException(4004, "用户不存在");
        }
        int beforeScore = u.getCreditScore();
        u.deductCredit(points);
        userMapper.updateById(u);

        // 记录信用变动日志
        CreditLog log = CreditLog.builder()
                .userId(userId)
                .changeAmount(-points)
                .reason(reason)
                .relatedType(relatedType)
                .relatedId(relatedId)
                .beforeScore(beforeScore)
                .afterScore(u.getCreditScore())
                .build();
        creditLogMapper.insert(log);
        log.info("用户 {}（ID={}）信用分变动: {} -> {}（{}）",
                u.getUsername(), userId, beforeScore, u.getCreditScore(), reason);
    }

    // ==================== 内部方法 ====================

    /**
     * 将 User 领域实体转换为 UserDTO 响应对象
     */
    private UserDTO toDTO(User u) {
        return UserDTO.builder()
                .id(u.getId())
                .studentId(u.getStudentId())
                .username(u.getUsername())
                .realName(u.getRealName())
                .phone(u.getPhone())
                .email(u.getEmail())
                .department(u.getDepartment())
                .className(u.getClassName())
                .role(u.getRole())
                .status(u.getStatus())
                .creditScore(u.getCreditScore())
                .createdAt(u.getCreatedAt())
                .build();
    }

    /**
     * 获取状态的中文名称，用于日志记录
     */
    private String statusName(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 0 -> "禁用";
            case 1 -> "启用";
            case 2 -> "冻结";
            default -> "未知(" + status + ")";
        };
    }
}
