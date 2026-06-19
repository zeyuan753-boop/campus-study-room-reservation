package com.csrs.notification.service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.notification.dto.NotificationDTO;

public interface NotificationService {
    void send(Long userId, String type, String title, String content, String relatedType, Long relatedId);
    Page<NotificationDTO> getMyNotifications(Long userId, int page, int size);
    void markAsRead(Long id); void markAllRead(Long userId); long getUnreadCount(Long userId);
}