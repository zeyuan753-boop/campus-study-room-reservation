package com.csrs.ai.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("user_behavior")
public class UserBehavior {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private String behaviorType; private String targetType;
    private Long targetId; private String sessionId; private String deviceInfo;
    private String ipAddress; private Long durationMs;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}