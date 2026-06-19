package com.csrs.user.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.user.domain.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户数据访问层 — 继承 MyBatis Plus BaseMapper，提供基础 CRUD 和自定义查询
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据学号精确查询用户
     *
     * @param studentId 学号/工号
     * @return 用户实体，未找到返回 null
     */
    @Select("SELECT * FROM sys_user WHERE student_id = #{studentId}")
    User selectByStudentId(@Param("studentId") String studentId);

    /**
     * 根据学号或姓名模糊搜索用户（管理员功能）
     *
     * @param keyword 搜索关键词
     * @return 匹配的用户列表
     */
    @Select("SELECT * FROM sys_user WHERE student_id LIKE CONCAT('%', #{keyword}, '%')" +
            " OR real_name LIKE CONCAT('%', #{keyword}, '%')" +
            " OR username LIKE CONCAT('%', #{keyword}, '%')" +
            " ORDER BY created_at DESC")
    List<User> searchByKeyword(@Param("keyword") String keyword);

    /**
     * 统计指定院系的用户数量
     *
     * @param department 院系名称
     * @return 该院系用户总数
     */
    @Select("SELECT COUNT(*) FROM sys_user WHERE department = #{department}")
    long countByDepartment(@Param("department") String department);
}
