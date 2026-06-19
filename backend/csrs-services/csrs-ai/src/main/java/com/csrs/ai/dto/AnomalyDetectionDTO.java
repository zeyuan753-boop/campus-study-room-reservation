package com.csrs.ai.dto;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
@Data @Builder
public class AnomalyDetectionDTO {
    private Long id; private Long userId; private BigDecimal anomalyScore;
    private String anomalyType; private String description; private LocalDateTime detectedAt;
    private Integer status; private List<FeatureContribution> contributions;

    @Data @Builder
    public static class FeatureContribution {
        private String feature; private BigDecimal score; private BigDecimal contribution;
    }
}