package com.csrs.violation.dto;
import lombok.Builder; import lombok.Data;
import java.time.LocalDateTime;
@Data @Builder
public class AppealDTO {
    private Long id, violationId, userId; private String reason, evidenceUrls;
    private Integer status; private LocalDateTime createdAt;
}