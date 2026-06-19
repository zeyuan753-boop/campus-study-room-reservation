package com.csrs.violation.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class CreateAppealDTO {
    @NotNull private Long violationId; @NotBlank private String reason; private String evidenceUrls;
}