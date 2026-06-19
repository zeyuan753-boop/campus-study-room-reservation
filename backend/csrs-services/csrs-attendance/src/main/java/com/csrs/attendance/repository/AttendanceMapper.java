package com.csrs.attendance.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.attendance.domain.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AttendanceMapper extends BaseMapper<AttendanceRecord> {
    @Select("SELECT * FROM attendance_record WHERE user_id = #{userId} AND DATE(created_at) = CURDATE()")
    List<AttendanceRecord> findTodayByUser(@Param("userId") Long userId);

    @Select("SELECT * FROM attendance_record WHERE status = 0 AND check_in_time IS NULL")
    List<AttendanceRecord> findExpiredNoShows();

    @Select("SELECT * FROM attendance_record WHERE user_id = #{userId} AND created_at >= #{since} ORDER BY created_at")
    List<AttendanceRecord> findByUserIdSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Select("SELECT * FROM attendance_record WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<AttendanceRecord> findByUserId(@Param("userId") Long userId);
}
