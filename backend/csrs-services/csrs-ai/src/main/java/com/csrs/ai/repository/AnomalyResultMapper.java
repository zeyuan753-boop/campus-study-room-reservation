package com.csrs.ai.repository;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.ai.domain.AnomalyResult;
import org.apache.ibatis.annotations.Mapper;
@Mapper
public interface AnomalyResultMapper extends BaseMapper<AnomalyResult> {}