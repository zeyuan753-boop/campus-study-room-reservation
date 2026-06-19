package com.csrs.ai.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("recommend_log")
public class RecommendLog {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private String strategy; private String requestContext;
    private String results; private Long clickedItemId; private String clickedItemType;
    private Integer conversion; private Integer responseTimeMs;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}