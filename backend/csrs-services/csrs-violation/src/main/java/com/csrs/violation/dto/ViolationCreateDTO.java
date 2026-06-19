package com.csrs.violation.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 创建违规记录请求DTO — 供内部服务和RabbitMQ事件使用
 */
@Data
@Builder
public class ViolationCreateDTO {
    private Long userId;
    private Long reservationId;
    private String violationType;
    private String source;
    private String description;
    private Integer creditDeduction;
    private Long aiAnomalyId;
}
