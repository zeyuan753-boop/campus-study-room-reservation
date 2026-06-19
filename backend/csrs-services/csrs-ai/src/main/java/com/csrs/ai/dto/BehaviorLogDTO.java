package com.csrs.ai.dto;
import lombok.Data;
@Data
public class BehaviorLogDTO {
    private Long userId; private String behaviorType; private String targetType;
    private Long targetId; private String sessionId; private Long durationMs;
}