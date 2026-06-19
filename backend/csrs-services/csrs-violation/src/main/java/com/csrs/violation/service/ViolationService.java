package com.csrs.violation.service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.violation.dto.AppealDTO;
import com.csrs.violation.dto.CreateAppealDTO;
import com.csrs.violation.dto.ViolationCreateDTO;
import com.csrs.violation.dto.ViolationDTO;
public interface ViolationService {
    Page<ViolationDTO> getMyViolations(Long userId, int page, int size);
    ViolationDTO getDetail(Long id);
    AppealDTO createAppeal(Long userId, CreateAppealDTO dto);
    Page<ViolationDTO> listViolations(String type, Integer status, int page, int size);
    void reviewViolation(Long id, Integer status, String comment, Long reviewerId);

    /**
     * 创建违规记录（供内部服务和RabbitMQ事件调用）
     */
    ViolationDTO createViolation(ViolationCreateDTO dto);
}