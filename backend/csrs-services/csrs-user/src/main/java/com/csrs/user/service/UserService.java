package com.csrs.user.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.user.dto.UpdateUserDTO;
import com.csrs.user.dto.UserDTO;

/**
 * 用户服务接口 — 提供用户信息的 CRUD 及状态管理能力
 *
 * @author CSRS Team
 * @since 1.0.0
 */
public interface UserService {

    /**
     * 根据用户 ID 查询用户详情
     *
     * @param id 用户主键 ID
     * @return 用户信息 DTO
     */
    UserDTO getById(Long id);

    /**
     * 根据学号精确查询用户
     *
     * @param studentId 学号/工号
     * @return 用户信息 DTO
     */
    UserDTO getByStudentId(String studentId);

    /**
     * 更新用户个人资料（仅允许修改姓名、手机号、邮箱、院系、班级）
     *
     * @param id  用户 ID
     * @param dto 要更新的字段（null 字段不更新）
     * @return 更新后的用户信息
     */
    UserDTO updateProfile(Long id, UpdateUserDTO dto);

    /**
     * 分页查询用户列表（管理员功能）
     *
     * @param page     页码（从1开始）
     * @param size     每页记录数
     * @param keyword  搜索关键词（学号/姓名/用户名），可为 null
     * @param status   状态筛选（null 表示全部）
     * @param role     角色筛选（null 表示全部）
     * @return 分页结果
     */
    Page<UserDTO> listUsers(int page, int size, String keyword, Integer status, Integer role);

    /**
     * 修改用户状态（启用/禁用/冻结）
     *
     * @param id     用户 ID
     * @param status 目标状态（1-启用 0-禁用 2-冻结）
     */
    void changeStatus(Long id, Integer status);

    /**
     * 管理员修改用户角色
     *
     * @param id   用户 ID
     * @param role 目标角色（1-学生 2-自习室管理员 3-系统管理员）
     */
    void changeRole(Long id, Integer role);

    /**
     * 扣除用户信用分（负数表示扣分）
     *
     * @param userId      用户 ID
     * @param points      扣除分值（正数，内部取负）
     * @param reason      扣分原因
     * @param relatedType 关联类型（VIOLATION/APPEAL）
     * @param relatedId   关联业务 ID
     */
    void deductCredit(Long userId, int points, String reason, String relatedType, Long relatedId);
}
