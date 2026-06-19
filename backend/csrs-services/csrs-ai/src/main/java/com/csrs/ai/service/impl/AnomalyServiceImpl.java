package com.csrs.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.ai.domain.AnomalyResult;
import com.csrs.ai.domain.UserProfile;
import com.csrs.ai.dto.AnomalyDetectionDTO;
import com.csrs.ai.repository.AnomalyResultMapper;
import com.csrs.ai.repository.UserProfileMapper;
import com.csrs.ai.service.AnomalyService;
import com.csrs.user.domain.User;
import com.csrs.user.repository.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j @Service @RequiredArgsConstructor
public class AnomalyServiceImpl implements AnomalyService {
    private final AnomalyResultMapper anomalyMapper;
    private final UserMapper userMapper;
    private final UserProfileMapper profileMapper;
    private final RabbitTemplate rabbitTemplate;
    private final FeatureExtractionService featureExtractionService;
    private final AnomalyDetectionEngine detectionEngine;

    @Override @Transactional
    public List<AnomalyDetectionDTO> detectAnomalies(Long userId) {
        List<AnomalyDetectionDTO> results = new ArrayList<>();
        User user = userMapper.selectById(userId);
        if (user == null) return results;

        UserProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        int totalReservations = profile != null ? profile.getTotalReservations() : 0;

        // 收集所有活跃用户用于群体统计
        List<User> allUsers = userMapper.selectList(new LambdaQueryWrapper<>());
        List<Long> allUserIds = allUsers.stream().map(User::getId).collect(java.util.stream.Collectors.toList());
        if (allUserIds.size() < 5) {
            // 数据不足时使用规则引擎降级方案
            return detectAnomaliesLegacy(userId);
        }

        // 提取特征向量
        Map<Long, double[]> allFeatures = featureExtractionService.extractFeatures(allUserIds);
        if (allFeatures.isEmpty()) return results;

        // 冷启动处理：新用户（< 5次预约）使用规则引擎
        double[] userFeatures = allFeatures.get(userId);
        if (userFeatures == null) {
            return detectAnomaliesLegacy(userId);
        }

        if (totalReservations < 5) {
            return detectAnomaliesColdStart(userId, user, userFeatures);
        }

        // 使用统计引擎检测异常
        Map<Long, AnomalyDetectionEngine.DetectionResult> detectionResults =
            detectionEngine.detect(allFeatures);

        AnomalyDetectionEngine.DetectionResult result = detectionResults.get(userId);
        if (result == null) return results;

        // 只对分数 >= 0.65 的用户创建异常记录
        if (result.anomalyScore().compareTo(BigDecimal.valueOf(0.65)) >= 0) {
            AnomalyResult ar = AnomalyResult.builder()
                .userId(userId)
                .anomalyScore(result.anomalyScore())
                .anomalyType(result.anomalyType())
                .featureVector(result.featureVector())
                .featureContributions(buildContributionsJson(result.contributions()))
                .status(0)
                .detectedAt(LocalDateTime.now())
                .build();
            anomalyMapper.insert(ar);

            AnomalyDetectionDTO dto = AnomalyDetectionDTO.builder()
                .id(ar.getId()).userId(userId)
                .anomalyScore(result.anomalyScore())
                .anomalyType(result.anomalyType())
                .description(result.description())
                .detectedAt(ar.getDetectedAt()).status(0)
                .contributions(result.contributions().stream()
                    .map(c -> AnomalyDetectionDTO.FeatureContribution.builder()
                        .feature(c.feature())
                        .score(BigDecimal.valueOf(c.score()))
                        .contribution(BigDecimal.valueOf(c.contribution()))
                        .build())
                    .collect(java.util.stream.Collectors.toList()))
                .build();
            results.add(dto);

            // 高危预警（分数 >= 0.80）发布到AI事件队列
            if (result.anomalyScore().compareTo(BigDecimal.valueOf(0.80)) >= 0) {
                Map<String, Object> alertEvent = new HashMap<>();
                alertEvent.put("userId", userId);
                alertEvent.put("anomalyId", ar.getId());
                alertEvent.put("title", "AI高危预警");
                alertEvent.put("content", "用户" + user.getRealName() + "（" + user.getStudentId()
                    + "）被检测为" + result.anomalyType() + "异常，分数:" + result.anomalyScore());
                rabbitTemplate.convertAndSend("csrs.exchange", "ai.highrisk", alertEvent);
            }
        }

        return results;
    }

    /**
     * 规则引擎降级方案（数据不足时使用）
     */
    private List<AnomalyDetectionDTO> detectAnomaliesLegacy(Long userId) {
        List<AnomalyDetectionDTO> results = new ArrayList<>();
        User user = userMapper.selectById(userId);
        if (user == null) return results;
        UserProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        int totalReservations = profile != null ? profile.getTotalReservations() : 0;
        int totalCompleted = profile != null ? profile.getTotalCompleted() : 0;

        if (totalReservations >= 10 && totalCompleted < totalReservations * 0.7) {
            double noshowRate = 1.0 - (double) totalCompleted / Math.max(totalReservations, 1);
            BigDecimal score = BigDecimal.valueOf(Math.min(noshowRate, 1.0)).setScale(4, RoundingMode.HALF_UP);
            if (score.compareTo(BigDecimal.valueOf(0.5)) >= 0) {
                AnomalyResult ar = AnomalyResult.builder().userId(userId).anomalyScore(score)
                    .anomalyType("ABNORMAL_SCHEDULE").status(0).detectedAt(LocalDateTime.now()).build();
                anomalyMapper.insert(ar);
                results.add(AnomalyDetectionDTO.builder().id(ar.getId()).userId(userId)
                    .anomalyScore(score).anomalyType("ABNORMAL_SCHEDULE")
                    .description("NoShow率过高: " + String.format("%.0f%%", noshowRate * 100))
                    .detectedAt(ar.getDetectedAt()).status(0).build());
            }
        }

        if (user.getCreditScore() < 60) {
            BigDecimal score = BigDecimal.valueOf(0.8).setScale(4, RoundingMode.HALF_UP);
            AnomalyResult ar = AnomalyResult.builder().userId(userId).anomalyScore(score)
                .anomalyType("CREDIT_DECLINE").status(0).detectedAt(LocalDateTime.now()).build();
            anomalyMapper.insert(ar);
            results.add(AnomalyDetectionDTO.builder().id(ar.getId()).userId(userId)
                .anomalyScore(score).anomalyType("CREDIT_DECLINE")
                .description("信用分严重下降: " + user.getCreditScore() + "分")
                .detectedAt(ar.getDetectedAt()).status(0).build());
        }
        return results;
    }

    /**
     * 冷启动处理（新用户，预约次数 < 5）
     */
    private List<AnomalyDetectionDTO> detectAnomaliesColdStart(Long userId, User user, double[] features) {
        List<AnomalyDetectionDTO> results = new ArrayList<>();
        // F8: noShowRate, F7: cancelRate
        double noShowRate = features[7];
        double cancelRate = features[6];

        if (noShowRate > 0.5 || cancelRate > 0.5) {
            BigDecimal score = BigDecimal.valueOf(0.75).setScale(4, RoundingMode.HALF_UP);
            AnomalyResult ar = AnomalyResult.builder().userId(userId).anomalyScore(score)
                .anomalyType("COLD_START").featureVector("{\"note\":\"数据不足，置信度较低\"}")
                .status(0).detectedAt(LocalDateTime.now()).build();
            anomalyMapper.insert(ar);
            results.add(AnomalyDetectionDTO.builder().id(ar.getId()).userId(userId)
                .anomalyScore(score).anomalyType("COLD_START")
                .description("新用户异常（NoShow率:" + String.format("%.0f%%", noShowRate * 100)
                    + ", 取消率:" + String.format("%.0f%%", cancelRate * 100) + "）- 数据不足，置信度较低")
                .detectedAt(ar.getDetectedAt()).status(0).build());
        }
        return results;
    }

    private String buildContributionsJson(List<AnomalyDetectionEngine.FeatureContribution> contributions) {
        if (contributions == null || contributions.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < contributions.size(); i++) {
            if (i > 0) sb.append(",");
            var c = contributions.get(i);
            sb.append("{\"feature\":\"").append(c.feature())
                .append("\",\"score\":").append(c.score())
                .append(",\"contribution\":").append(c.contribution()).append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    @Override @Transactional
    public void batchDetect() {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<>());
        for (User u : users) {
            try { detectAnomalies(u.getId()); }
            catch (Exception e) { log.warn("异常检测失败 userId={}", u.getId()); }
        }
        log.info("批量异常检测完成, 共{}个用户", users.size());
    }

    @Override @Transactional
    public void reviewAnomaly(Long id, String result, String comment, Long reviewerId) {
        AnomalyResult ar = anomalyMapper.selectById(id);
        if (ar == null) return;
        int newStatus = result.equals("CONFIRM") ? 1 : result.equals("REJECT") ? 2 : 3;
        ar.setStatus(newStatus); ar.setReviewResult(result);
        ar.setReviewedBy(reviewerId); ar.setReviewedAt(LocalDateTime.now());
        anomalyMapper.updateById(ar);

        // 确认异常 → 同步创建违规记录
        if ("CONFIRM".equals(result)) {
            User user = userMapper.selectById(ar.getUserId());
            String userName = user != null ? user.getRealName() : "未知用户";
            String violationType = mapAnomalyTypeToViolationType(ar.getAnomalyType());
            int deduction = getDeductionForType(ar.getAnomalyType());

            Map<String, Object> event = new HashMap<>();
            event.put("userId", ar.getUserId());
            event.put("violationType", violationType);
            event.put("source", "AI");
            event.put("description", "AI检测异常（分数:" + ar.getAnomalyScore()
                + ", 类型:" + ar.getAnomalyType() + "），管理员确认。用户:" + userName);
            event.put("creditDeduction", deduction);
            event.put("aiAnomalyId", ar.getId());
            rabbitTemplate.convertAndSend("csrs.exchange", "violation.ai", event);

            log.info("AI异常已确认并同步违规: anomalyId={}, userId={}, type={}",
                id, ar.getUserId(), violationType);
        }
    }

    @Override
    public Page<AnomalyDetectionDTO> listAnomalies(String type, Integer status, int pageNum, int size) {
        LambdaQueryWrapper<AnomalyResult> w = new LambdaQueryWrapper<>();
        if (type != null && !type.isEmpty()) w.eq(AnomalyResult::getAnomalyType, type);
        if (status != null) w.eq(AnomalyResult::getStatus, status);
        w.orderByDesc(AnomalyResult::getDetectedAt);

        Page<AnomalyResult> result = anomalyMapper.selectPage(new Page<>(pageNum, size), w);
        return (Page<AnomalyDetectionDTO>) result.convert(ar -> {
            User user = userMapper.selectById(ar.getUserId());
            return AnomalyDetectionDTO.builder()
                .id(ar.getId()).userId(ar.getUserId())
                .anomalyScore(ar.getAnomalyScore()).anomalyType(ar.getAnomalyType())
                .description(buildDescription(ar, user))
                .detectedAt(ar.getDetectedAt()).status(ar.getStatus()).build();
        });
    }

    @Override
    public AnomalyDetectionDTO getAnomalyDetail(Long id) {
        AnomalyResult ar = anomalyMapper.selectById(id);
        if (ar == null) return null;
        User user = userMapper.selectById(ar.getUserId());
        return AnomalyDetectionDTO.builder()
            .id(ar.getId()).userId(ar.getUserId())
            .anomalyScore(ar.getAnomalyScore()).anomalyType(ar.getAnomalyType())
            .description(buildDescription(ar, user))
            .detectedAt(ar.getDetectedAt()).status(ar.getStatus()).build();
    }

    @Override
    public Map<String, Object> getStats() {
        long pending = anomalyMapper.selectCount(
            new LambdaQueryWrapper<AnomalyResult>().eq(AnomalyResult::getStatus, 0));
        long today = anomalyMapper.selectCount(
            new LambdaQueryWrapper<AnomalyResult>()
                .ge(AnomalyResult::getDetectedAt, LocalDate.now().atStartOfDay()));
        long confirmed = anomalyMapper.selectCount(
            new LambdaQueryWrapper<AnomalyResult>().eq(AnomalyResult::getStatus, 1));
        long rejected = anomalyMapper.selectCount(
            new LambdaQueryWrapper<AnomalyResult>().eq(AnomalyResult::getStatus, 2));
        long total = confirmed + rejected;
        int accuracy = total > 0 ? (int) Math.round(100.0 * confirmed / total) : 0;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("pending", pending);
        stats.put("detectedToday", today);
        stats.put("confirmedCount", confirmed);
        stats.put("accuracy", accuracy);
        return stats;
    }

    // ==================== 内部方法 ====================

    private String buildDescription(AnomalyResult ar, User user) {
        String prefix = user != null ? user.getRealName() + "（" + user.getStudentId() + "）" : "用户#" + ar.getUserId();
        String typeDesc = switch (ar.getAnomalyType() != null ? ar.getAnomalyType() : "") {
            case "ABNORMAL_SCHEDULE" -> "异常考勤模式";
            case "CREDIT_DECLINE" -> "信用分持续下降";
            case "PROXY_SUSPECT" -> "代签嫌疑";
            case "GHOST_OCCUPY" -> "幽灵占座嫌疑";
            case "ABNORMAL_TIME" -> "异常时段预约";
            case "COLD_START" -> "新用户（数据不足）";
            case "MULTI_FACTOR" -> "多因素异常";
            default -> "未知异常类型";
        };
        return prefix + " — " + typeDesc + "（分数:" + ar.getAnomalyScore() + "）";
    }

    private String mapAnomalyTypeToViolationType(String anomalyType) {
        return switch (anomalyType != null ? anomalyType : "") {
            case "ABNORMAL_SCHEDULE" -> "NOSHOW";
            case "CREDIT_DECLINE" -> "NOSHOW";
            case "PROXY_SUSPECT" -> "PROXY";
            case "GHOST_OCCUPY" -> "GHOST";
            default -> "NOSHOW";
        };
    }

    private int getDeductionForType(String anomalyType) {
        return switch (anomalyType != null ? anomalyType : "") {
            case "PROXY_SUSPECT" -> 20;
            case "GHOST_OCCUPY" -> 15;
            case "ABNORMAL_SCHEDULE" -> 10;
            case "CREDIT_DECLINE" -> 10;
            default -> 10;
        };
    }
}
