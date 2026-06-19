package com.csrs.auth.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.auth.domain.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
