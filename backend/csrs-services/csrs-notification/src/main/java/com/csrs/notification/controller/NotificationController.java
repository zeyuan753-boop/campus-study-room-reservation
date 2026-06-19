package com.csrs.notification.controller;
import com.csrs.common.core.result.R;
import com.csrs.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "通知管理") @RestController @RequestMapping("/api/v1/notifications") @RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @Operation(summary = "我的通知") @GetMapping("/my")
    public R<?> myNotifications(@RequestParam Long userId, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return R.ok(notificationService.getMyNotifications(userId, page, size));
    }

    @Operation(summary = "未读数量") @GetMapping("/unread-count")
    public R<Long> unreadCount(@RequestParam Long userId) { return R.ok(notificationService.getUnreadCount(userId)); }

    @Operation(summary = "标记已读") @PutMapping("/{id}/read")
    public R<Void> markRead(@PathVariable Long id) { notificationService.markAsRead(id); return R.ok(); }

    @Operation(summary = "全部已读") @PutMapping("/read-all")
    public R<Void> markAllRead(@RequestParam Long userId) { notificationService.markAllRead(userId); return R.ok(); }
}