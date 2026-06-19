package com.csrs.violation.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("appeal")
public class Appeal {
    @TableId(type = IdType.AUTO) private Long id;
    private Long violationId; private Long userId;
    private String reason; private String evidenceUrls;
    private Integer status; private Long handledBy;
    private LocalDateTime handledAt; private String handlerComment;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}