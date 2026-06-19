package com.csrs.ai.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("anomaly_result")
public class AnomalyResult {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private BigDecimal anomalyScore; private String anomalyType;
    private String featureVector; private String featureContributions;
    private Integer status; private LocalDateTime detectedAt;
    private Long reviewedBy; private LocalDateTime reviewedAt;
    private String reviewResult;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}