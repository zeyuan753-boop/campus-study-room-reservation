package com.csrs.notification.listener;
import com.csrs.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import java.util.Map;

@Slf4j @Component @RequiredArgsConstructor
public class NotificationEventListener {
    private final NotificationService notificationService;

    /**
     * 违规通知 — 监听 violation.queue (binding: violation.#)
     */
    @RabbitListener(queues = "violation.queue")
    public void handleViolationEvent(Map<String, Object> event) {
        Long userId = toLong(event.get("userId"));
        String desc = String.valueOf(event.getOrDefault("description", ""));
        Integer deduction = toInt(event.get("creditDeduction"));
        Long violationId = toLong(event.get("violationId"));

        if (userId == null) {
            log.warn("违规通知事件缺少userId: {}", event);
            return;
        }

        String source = String.valueOf(event.getOrDefault("source", "AUTO"));
        String title = "AI".equals(source) ? "AI预警违规通知" : "违规通知";
        String content = "您有一条违规记录：" + desc +
            (deduction != null ? "，扣除信用分" + deduction + "分。" : "。") +
            "请及时查看。";

        notificationService.send(userId, "VIOLATION", title, content, "VIOLATION", violationId);
        log.info("违规通知已发送: userId={}, type={}, deduction={}", userId,
            event.getOrDefault("violationType", "UNKNOWN"), deduction);
    }

    /**
     * 通用通知 — 监听 notification.queue (binding: notification.#)
     */
    @RabbitListener(queues = "notification.queue")
    public void handleNotificationEvent(Map<String, Object> event) {
        Long userId = toLong(event.get("userId"));
        String title = String.valueOf(event.getOrDefault("title", "系统通知"));
        String content = String.valueOf(event.getOrDefault("content", ""));
        String relatedType = String.valueOf(event.getOrDefault("relatedType", ""));

        if (userId == null) {
            log.warn("通知事件缺少userId: {}", event);
            return;
        }

        notificationService.send(userId, "REMINDER", title, content,
            "null".equals(relatedType) || relatedType.isEmpty() ? null : relatedType, null);
        log.info("通用通知已发送: userId={}, title={}", userId, title);
    }

    /**
     * AI高危预警通知 — 监听 ai.event.queue (binding: ai.#)
     */
    @RabbitListener(queues = "ai.event.queue")
    public void handleAiAlertEvent(Map<String, Object> event) {
        Long userId = toLong(event.get("userId"));
        String title = String.valueOf(event.getOrDefault("title", "AI预警"));
        String content = String.valueOf(event.getOrDefault("content", ""));

        if (userId == null) {
            log.warn("AI预警事件缺少userId: {}", event);
            return;
        }

        // 发送通知给用户
        notificationService.send(userId, "AI_ALERT", title, content, "ANOMALY",
            toLong(event.get("anomalyId")));
        log.info("AI预警通知已发送: userId={}, anomalId={}", userId, event.get("anomalyId"));
    }

    private Long toLong(Object obj) {
        if (obj instanceof Number n) return n.longValue();
        if (obj instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    private Integer toInt(Object obj) {
        if (obj instanceof Number n) return n.intValue();
        if (obj instanceof String s) {
            try { return Integer.parseInt(s); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }
}
