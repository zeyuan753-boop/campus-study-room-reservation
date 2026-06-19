package com.csrs.user.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.user.domain.CreditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CreditLogMapper extends BaseMapper<CreditLog> {

    @Select("SELECT * FROM credit_log WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<CreditLog> findByUserId(@Param("userId") Long userId);
}
