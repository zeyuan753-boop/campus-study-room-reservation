package com.csrs.violation.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("violation")
public class Violation {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private Long reservationId;
    private String violationType; private String source;
    private String description; private Integer creditDeduction;
    private Integer status; private Long aiAnomalyId;
    private Long reviewedBy; private LocalDateTime reviewedAt;
    private String reviewComment;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}