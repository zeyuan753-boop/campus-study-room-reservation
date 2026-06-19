package com.csrs.reservation.task;

import com.csrs.reservation.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时扫描未签到/未签退的预约，自动标记NoShow并发布违规事件
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NoShowScheduledTask {

    private final JdbcTemplate jdbcTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ReservationService reservationService;

    /**
     * 每5分钟扫描一次过期未签到的预约
     */
    @Scheduled(fixedRate = 300000)
    public void processNoShows() {
        try {
            // 1. 查找今天及之前、预约时段已过但未签到的预约(状态=0)
            List<Map<String, Object>> noShows = jdbcTemplate.queryForList(
                "SELECT r.id, r.user_id, r.room_id, r.seat_id, r.reservation_date, r.start_time, r.end_time " +
                "FROM reservation r WHERE r.status = 0 " +
                "AND CONCAT(r.reservation_date, ' ', r.end_time) < NOW()");

            for (Map<String, Object> row : noShows) {
                Long reservationId = ((Number) row.get("id")).longValue();
                Long userId = ((Number) row.get("user_id")).longValue();
                Long roomId = ((Number) row.get("room_id")).longValue();
                Long seatId = ((Number) row.get("seat_id")).longValue();

                // 更新预约状态为NoShow(4)
                jdbcTemplate.update("UPDATE reservation SET status = 4 WHERE id = ?", reservationId);

                // 扣减用户信用分 (NoShow: -10)
                jdbcTemplate.update(
                    "UPDATE sys_user SET credit_score = GREATEST(0, credit_score - 10) WHERE id = ?",
                    userId);

                // 记录信用变动日志
                Integer beforeScore = jdbcTemplate.queryForObject(
                    "SELECT credit_score FROM sys_user WHERE id = ?", Integer.class, userId);
                jdbcTemplate.update(
                    "INSERT INTO credit_log (user_id, change_amount, reason, related_type, related_id, before_score, after_score, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, NOW())",
                    userId, -10,
                    "NOSHOW违规（预约日期:" + row.get("reservation_date") + " 时段:" + row.get("start_time") + "-" + row.get("end_time") + "）",
                    "VIOLATION", reservationId,
                    beforeScore != null ? beforeScore + 10 : 100,  // before = after + 10
                    beforeScore != null ? beforeScore : 90);

                // 释放座位
                jdbcTemplate.update("UPDATE seat SET status = 1 WHERE id = ?", seatId);
                jdbcTemplate.update(
                    "UPDATE study_room SET available_seats = LEAST(total_seats, available_seats + 1) WHERE id = ? AND available_seats < total_seats",
                    roomId);

                // 发布违规事件到RabbitMQ（触发违规记录创建和通知发送）
                Map<String, Object> event = new HashMap<>();
                event.put("violationId", reservationId);  // 临时使用reservationId，实际由ViolationEventHandler处理
                event.put("userId", userId);
                event.put("reservationId", reservationId);
                event.put("violationType", "NOSHOW");
                event.put("source", "AUTO");
                event.put("description",
                    "预约时段已过未签到（预约日期:" + row.get("reservation_date") +
                    " 时段:" + row.get("start_time") + "-" + row.get("end_time") + "）");
                event.put("creditDeduction", 10);
                rabbitTemplate.convertAndSend("csrs.exchange", "violation.noshow", event);

                // 同时创建违规记录（直写DB保证可靠性）
                jdbcTemplate.update(
                    "INSERT INTO violation (user_id, reservation_id, violation_type, source, description, credit_deduction, status, created_at) " +
                    "VALUES (?, ?, 'NOSHOW', 'AUTO', ?, 10, 0, NOW())",
                    userId, reservationId,
                    "预约时段已过未签到（预约日期:" + row.get("reservation_date") +
                    " 时段:" + row.get("start_time") + "-" + row.get("end_time") + "）");

                log.info("NoShow违规已处理: reservationId={}, userId={}", reservationId, userId);
            }
        } catch (Exception e) {
            log.error("NoShow定时任务执行失败", e);
        }
    }
}
