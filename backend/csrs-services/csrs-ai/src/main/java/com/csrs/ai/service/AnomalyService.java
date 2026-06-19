package com.csrs.ai.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.ai.dto.AnomalyDetectionDTO;

import java.util.List;
import java.util.Map;

public interface AnomalyService {
    List<AnomalyDetectionDTO> detectAnomalies(Long userId);
    void batchDetect();
    void reviewAnomaly(Long id, String result, String comment, Long reviewerId);

    /** 分页查询异常列表 */
    Page<AnomalyDetectionDTO> listAnomalies(String type, Integer status, int page, int size);

    /** 查询异常详情 */
    AnomalyDetectionDTO getAnomalyDetail(Long id);

    /** 获取预警统计数据 */
    Map<String, Object> getStats();
}