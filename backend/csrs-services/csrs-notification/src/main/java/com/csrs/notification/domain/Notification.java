package com.csrs.notification.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("notification")
public class Notification {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private String type; private String channel;
    private String title; private String content; private Integer status;
    private String relatedType; private Long relatedId;
    private LocalDateTime sentAt; private LocalDateTime readAt;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}