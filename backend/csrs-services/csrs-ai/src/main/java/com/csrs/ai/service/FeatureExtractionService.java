package com.csrs.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csrs.ai.domain.UserProfile;
import com.csrs.ai.repository.UserProfileMapper;
import com.csrs.attendance.domain.AttendanceRecord;
import com.csrs.attendance.repository.AttendanceMapper;
import com.csrs.reservation.domain.Reservation;
import com.csrs.reservation.repository.ReservationMapper;
import com.csrs.user.domain.User;
import com.csrs.user.repository.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 特征工程服务 — 为异常检测构建12维特征向量
 * 对应 UC08 中定义的特征 F1-F12
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeatureExtractionService {

    private final AttendanceMapper attendanceMapper;
    private final ReservationMapper reservationMapper;
    private final UserMapper userMapper;
    private final UserProfileMapper profileMapper;

    private static final int FEATURE_COUNT = 12;
    private static final int HISTORY_DAYS = 30;

    /**
     * 为一组用户提取特征向量
     * @param userIds 用户ID列表
     * @return Map<userId, double[12]> 特征向量
     */
    public Map<Long, double[]> extractFeatures(List<Long> userIds) {
        LocalDateTime since = LocalDateTime.now().minusDays(HISTORY_DAYS);
        Map<Long, double[]> features = new LinkedHashMap<>();

        for (Long userId : userIds) {
            try {
                double[] fv = extractUserFeatures(userId, since);
                if (fv != null) {
                    features.put(userId, fv);
                }
            } catch (Exception e) {
                log.warn("特征提取失败 userId={}: {}", userId, e.getMessage());
            }
        }
        log.info("特征提取完成: {}个用户", features.size());
        return features;
    }

    /**
     * 为单个用户提取12维特征
     */
    private double[] extractUserFeatures(Long userId, LocalDateTime since) {
        // 获取该用户的考勤和预约数据
        List<AttendanceRecord> attendances = attendanceMapper.findByUserIdSince(userId, since);
        List<Reservation> reservations = reservationMapper.findByUserIdSince(userId, since);
        User user = userMapper.selectById(userId);
        UserProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        if (reservations.isEmpty() && attendances.isEmpty()) return null;

        int totalRes = reservations.size();
        int totalAtt = attendances.size();

        // 只统计有签到记录的出勤
        List<AttendanceRecord> checkedIn = attendances.stream()
            .filter(a -> a.getCheckInTime() != null)
            .collect(Collectors.toList());

        // ---- F1: 签到时间偏移均值（分钟） ----
        double f1 = 0;
        if (!checkedIn.isEmpty()) {
            double[] offsets = new double[checkedIn.size()];
            int idx = 0;
            for (AttendanceRecord a : checkedIn) {
                Reservation res = findReservation(reservations, a.getReservationId());
                if (res != null) {
                    offsets[idx++] = ChronoUnit.MINUTES.between(res.getStartTime().atDate(res.getReservationDate()),
                        a.getCheckInTime());
                } else {
                    offsets[idx++] = 0;
                }
            }
            f1 = mean(offsets, 0, idx);
        }

        // ---- F2: 签到时间偏移标准差 ----
        double f2 = 0;
        if (!checkedIn.isEmpty() && checkedIn.size() >= 2) {
            double[] offsets = new double[checkedIn.size()];
            int idx = 0;
            for (AttendanceRecord a : checkedIn) {
                Reservation res = findReservation(reservations, a.getReservationId());
                if (res != null) {
                    offsets[idx++] = ChronoUnit.MINUTES.between(res.getStartTime().atDate(res.getReservationDate()),
                        a.getCheckInTime());
                } else {
                    offsets[idx++] = 0;
                }
            }
            f2 = stdDev(offsets, 0, idx, f1);
        }

        // ---- F3: 使用时长均值（分钟） ----
        double f3 = 0;
        List<AttendanceRecord> completed = attendances.stream()
            .filter(a -> a.getActualDuration() != null && a.getActualDuration() > 0)
            .collect(Collectors.toList());
        if (!completed.isEmpty()) {
            f3 = completed.stream().mapToInt(AttendanceRecord::getActualDuration).average().orElse(0);
        }

        // ---- F4: 使用时长方差 ----
        double f4 = 0;
        if (completed.size() >= 2) {
            double mean3 = f3;
            f4 = Math.sqrt(completed.stream()
                .mapToDouble(a -> Math.pow(a.getActualDuration() - mean3, 2))
                .average().orElse(0));
        }

        // ---- F5: 签到设备熵值（Shannon熵） ----
        double f5 = computeShannonEntropy(
            checkedIn.stream()
                .map(a -> a.getCheckInDevice() != null ? a.getCheckInDevice() : "unknown")
                .collect(Collectors.toList()));

        // ---- F6: 签到IP熵值（Shannon熵） ----
        double f6 = computeShannonEntropy(
            checkedIn.stream()
                .map(a -> a.getCheckInIp() != null ? a.getCheckInIp() : "unknown")
                .collect(Collectors.toList()));

        // ---- F7: 取消率 ----
        int cancelled = (int) reservations.stream().filter(r -> r.getStatus() == 3).count();
        double f7 = totalRes > 0 ? (double) cancelled / totalRes : 0;

        // ---- F8: NoShow率 ----
        int noShows = (int) reservations.stream().filter(r -> r.getStatus() == 4).count();
        double f8 = totalRes > 0 ? (double) noShows / totalRes : 0;

        // ---- F9: 信用分变化率 ----
        double f9 = 0;
        if (user != null && profile != null && profile.getTotalReservations() > 0) {
            // 用信用分偏离满分100的程度作为变化率估算
            f9 = (100.0 - user.getCreditScore()) / Math.max(HISTORY_DAYS, 1);
        }

        // ---- F10: 工作日预约占比 ----
        int weekdayCount = 0;
        for (Reservation r : reservations) {
            if (r.getReservationDate() != null) {
                int dow = r.getReservationDate().getDayOfWeek().getValue();
                if (dow >= 1 && dow <= 5) weekdayCount++;
            }
        }
        double f10 = totalRes > 0 ? (double) weekdayCount / totalRes : 0;

        // ---- F11: 相邻预约间隔均值（天） ----
        double f11 = 0;
        if (reservations.size() >= 2) {
            List<Reservation> sorted = reservations.stream()
                .filter(r -> r.getReservationDate() != null)
                .sorted(Comparator.comparing(Reservation::getReservationDate)
                    .thenComparing(Reservation::getStartTime))
                .collect(Collectors.toList());
            if (sorted.size() >= 2) {
                double[] gaps = new double[sorted.size() - 1];
                for (int i = 1; i < sorted.size(); i++) {
                    gaps[i - 1] = ChronoUnit.DAYS.between(
                        sorted.get(i - 1).getReservationDate(), sorted.get(i).getReservationDate());
                }
                f11 = mean(gaps, 0, gaps.length);
            }
        }

        // ---- F12: 单日预约密度 ----
        Map<java.time.LocalDate, Long> dayCount = reservations.stream()
            .collect(Collectors.groupingBy(Reservation::getReservationDate, Collectors.counting()));
        double f12 = dayCount.values().stream().mapToLong(Long::longValue).average().orElse(0);

        return new double[]{f1, f2, f3, f4, f5, f6, f7, f8, f9, f10, f11, f12};
    }

    // ==================== 工具方法 ====================

    private Reservation findReservation(List<Reservation> reservations, Long reservationId) {
        return reservations.stream()
            .filter(r -> r.getId().equals(reservationId))
            .findFirst().orElse(null);
    }

    /**
     * Shannon熵: H = -Σ(p_i × log₂(p_i))
     */
    private double computeShannonEntropy(List<String> values) {
        if (values.isEmpty()) return 0;
        Map<String, Long> freq = values.stream()
            .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        double n = values.size();
        double entropy = 0;
        for (long count : freq.values()) {
            double p = count / n;
            if (p > 0) entropy -= p * (Math.log(p) / Math.log(2));
        }
        return entropy;
    }

    private double mean(double[] arr, int from, int to) {
        if (to <= from) return 0;
        double sum = 0;
        for (int i = from; i < to; i++) sum += arr[i];
        return sum / (to - from);
    }

    private double stdDev(double[] arr, int from, int to, double mean) {
        if (to - from < 2) return 0;
        double sumSq = 0;
        for (int i = from; i < to; i++) sumSq += Math.pow(arr[i] - mean, 2);
        return Math.sqrt(sumSq / (to - from));
    }
}
