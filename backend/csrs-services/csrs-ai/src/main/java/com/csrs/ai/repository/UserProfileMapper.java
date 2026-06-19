package com.csrs.ai.repository;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.ai.domain.UserProfile;
import org.apache.ibatis.annotations.Mapper;
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {}