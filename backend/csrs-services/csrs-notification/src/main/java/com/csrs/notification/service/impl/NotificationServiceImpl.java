package com.csrs.notification.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.notification.domain.Notification;
import com.csrs.notification.dto.NotificationDTO;
import com.csrs.notification.repository.NotificationMapper;
import com.csrs.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Slf4j @Service @RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper notificationMapper;

    @Override @Transactional
    public void send(Long userId, String type, String title, String content, String relatedType, Long relatedId) {
        Notification n = Notification.builder().userId(userId).type(type).channel("PUSH").title(title).content(content).status(1).relatedType(relatedType).relatedId(relatedId).sentAt(LocalDateTime.now()).build();
        notificationMapper.insert(n);
    }

    @Override
    public Page<NotificationDTO> getMyNotifications(Long userId, int page, int size) {
        LambdaQueryWrapper<Notification> w = new LambdaQueryWrapper<>();
        w.eq(Notification::getUserId, userId).orderByDesc(Notification::getCreatedAt);
        return (Page<NotificationDTO>) notificationMapper.selectPage(new Page<>(page, size), w).convert(n -> NotificationDTO.builder().id(n.getId()).userId(n.getUserId()).type(n.getType()).channel(n.getChannel()).title(n.getTitle()).content(n.getContent()).status(n.getStatus()).sentAt(n.getSentAt()).readAt(n.getReadAt()).createdAt(n.getCreatedAt()).build());
    }

    @Override @Transactional
    public void markAsRead(Long id) {
        Notification n = notificationMapper.selectById(id);
        if (n != null && n.getStatus() != 2) { n.setStatus(2); n.setReadAt(LocalDateTime.now()); notificationMapper.updateById(n); }
    }

    @Override @Transactional
    public void markAllRead(Long userId) {
        notificationMapper.update(new LambdaUpdateWrapper<Notification>().eq(Notification::getUserId, userId).ne(Notification::getStatus, 2).set(Notification::getStatus, 2).set(Notification::getReadAt, LocalDateTime.now()));
    }

    @Override
    public long getUnreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>().eq(Notification::getUserId, userId).ne(Notification::getStatus, 2));
    }
}