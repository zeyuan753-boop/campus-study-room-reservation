package com.csrs.user.controller;

import com.csrs.common.core.result.R;
import com.csrs.user.dto.UpdateUserDTO;
import com.csrs.user.dto.UserDTO;
import com.csrs.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户管理控制器 — 提供用户信息查询、更新及管理员管理接口
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Tag(name = "用户管理", description = "用户信息查询、修改、列表管理相关接口")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ==================== 个人信息 ====================

    /**
     * 获取个人信息
     */
    @Operation(summary = "获取个人信息", description = "根据用户ID获取个人详细信息")
    @GetMapping("/profile")
    public R<UserDTO> profile(
            @Parameter(description = "用户ID", required = true) @RequestParam Long userId) {
        return R.ok(userService.getById(userId));
    }

    /**
     * 根据学号获取用户信息
     */
    @Operation(summary = "根据学号查询用户", description = "通过学号精确查找用户信息")
    @GetMapping("/by-student-id")
    public R<UserDTO> getByStudentId(
            @Parameter(description = "学号/工号", required = true) @RequestParam String studentId) {
        return R.ok(userService.getByStudentId(studentId));
    }

    /**
     * 更新个人资料
     */
    @Operation(summary = "更新个人资料", description = "修改当前用户的姓名、手机号、邮箱、院系、班级等信息")
    @PutMapping("/profile")
    public R<UserDTO> updateProfile(
            @Parameter(description = "用户ID", required = true) @RequestParam Long userId,
            @Valid @RequestBody UpdateUserDTO dto) {
        return R.ok(userService.updateProfile(userId, dto));
    }

    // ==================== 管理员接口 ====================

    /**
     * 分页查询用户列表（管理员）
     */
    @Operation(summary = "用户列表（管理员）", description = "支持按关键词、状态、角色筛选的分页查询")
    @GetMapping
    public R<?> listUsers(
            @Parameter(description = "搜索关键词（学号/姓名/用户名）") @RequestParam(required = false) String keyword,
            @Parameter(description = "状态筛选（1启用/0禁用/2冻结）") @RequestParam(required = false) Integer status,
            @Parameter(description = "角色筛选（1学生/2管理员/3超级管理员）") @RequestParam(required = false) Integer role,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.listUsers(page, size, keyword, status, role));
    }

    /**
     * 修改用户状态（管理员）
     */
    @Operation(summary = "修改用户状态（管理员）", description = "启用/禁用/冻结指定用户")
    @PutMapping("/{id}/status")
    public R<Void> changeStatus(
            @Parameter(description = "用户ID", required = true) @PathVariable Long id,
            @Parameter(description = "目标状态（1启用/0禁用/2冻结）", required = true) @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return R.ok();
    }

    /**
     * 修改用户角色（管理员）
     */
    @Operation(summary = "修改用户角色（管理员）", description = "变更指定用户的角色权限")
    @PutMapping("/{id}/role")
    public R<Void> changeRole(
            @Parameter(description = "用户ID", required = true) @PathVariable Long id,
            @Parameter(description = "目标角色（1学生/2管理员/3超级管理员）", required = true) @RequestParam Integer role) {
        userService.changeRole(id, role);
        return R.ok();
    }

    // ==================== 信用相关 ====================

    /**
     * 获取用户信用记录（暂返回占位响应，后续由 csrs-violation 服务提供完整实现）
     */
    @Operation(summary = "获取信用记录", description = "查询指定用户的信用积分变动历史")
    @GetMapping("/credit-logs")
    public R<String> creditLogs(
            @Parameter(description = "用户ID", required = true) @RequestParam Long userId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") int size) {
        return R.ok("信用记录查询成功（完整功能将在 csrs-violation 服务中实现）");
    }
}
