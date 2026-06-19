package com.csrs.violation.listener;

import com.csrs.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 违规事件处理器 — 监听 violation.queue，执行信用分扣减和通知发送
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ViolationEventHandler {

    private final UserService userService;
    private final RabbitTemplate rabbitTemplate;

    /**
     * 处理违规创建后的事件：扣减信用分 + 发送通知
     */
    @RabbitListener(queues = "violation.process.queue")
    public void handleViolationCreated(Map<String, Object> event) {
        Long violationId = toLong(event.get("violationId"));
        Long userId = toLong(event.get("userId"));
        String violationType = String.valueOf(event.getOrDefault("violationType", "UNKNOWN"));
        String description = String.valueOf(event.getOrDefault("description", ""));
        Integer creditDeduction = toInt(event.get("creditDeduction"));

        if (userId == null || creditDeduction == null) {
            log.warn("违规事件参数缺失: {}", event);
            return;
        }

        try {
            // 扣减信用分
            userService.deductCredit(userId, creditDeduction,
                    violationType + "违规", "VIOLATION", violationId);
            log.info("信用分扣减完成: userId={}, deduction={}, violationId={}",
                    userId, creditDeduction, violationId);

            // 发送违规通知给用户
            Map<String, Object> notificationEvent = new HashMap<>();
            notificationEvent.put("userId", userId);
            notificationEvent.put("title", "违规通知");
            notificationEvent.put("content",
                    "您有一条违规记录：" + description + "，扣除信用分" + creditDeduction + "分。请及时查看。");
            notificationEvent.put("relatedType", "VIOLATION");
            notificationEvent.put("relatedId", violationId);
            rabbitTemplate.convertAndSend("csrs.exchange", "notification.violation", notificationEvent);
        } catch (Exception e) {
            log.error("处理违规事件失败: userId={}, violationId={}", userId, violationId, e);
        }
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
