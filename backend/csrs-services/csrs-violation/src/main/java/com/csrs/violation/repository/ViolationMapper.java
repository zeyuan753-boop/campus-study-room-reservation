package com.csrs.violation.repository;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.violation.domain.Violation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;
@Mapper
public interface ViolationMapper extends BaseMapper<Violation> {
    @Select("SELECT * FROM violation WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<Violation> findByUserId(@Param("userId") Long userId);
    @Select("SELECT * FROM violation WHERE status = 0 ORDER BY created_at DESC")
    List<Violation> findPending();
}