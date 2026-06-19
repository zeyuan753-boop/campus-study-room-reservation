package com.csrs.notification.dto;
import lombok.Builder; import lombok.Data;
import java.time.LocalDateTime;
@Data @Builder
public class NotificationDTO {
    private Long id, userId; private String type, channel, title, content;
    private Integer status; private LocalDateTime sentAt, readAt, createdAt;
}