package com.csrs.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * 统计异常检测引擎 — 使用Modified Z-Score (MAD-based) 进行多维特征异常评分
 *
 * 核心算法：
 * 1. 对每个特征维度计算 Median 和 MAD（Median Absolute Deviation）
 * 2. 使用 Modified Z-Score: mz = 0.6745 × (x - median) / MAD
 * 3. 按维度权重进行加权综合评分
 * 4. 归一化至 [0, 1] 并分类异常类型
 */
@Slf4j
@Component
public class AnomalyDetectionEngine {

    private static final int FEATURE_COUNT = 12;
    private static final double MAD_SCALE = 0.6745;  // 使MAD与标准差可比

    /** 特征权重：F5/F6（设备/IP熵）用于代签检测，F8（NoShow）和F9（信用变化）权重更高 */
    private static final double[] FEATURE_WEIGHTS = {
        1.0,   // F1: signInTimeOffsetMean
        1.0,   // F2: signInTimeOffsetStd
        1.0,   // F3: usageDurationMean
        1.0,   // F4: usageDurationStd
        1.5,   // F5: deviceEntropy — 代签检测关键特征
        1.5,   // F6: ipEntropy — 代签检测关键特征
        1.0,   // F7: cancelRate
        1.3,   // F8: noShowRate
        1.3,   // F9: creditChangeRate
        1.0,   // F10: weekdayRatio
        1.0,   // F11: adjacentIntervalMean
        1.0    // F12: dailyDensity
    };

    /**
     * 检测结果
     */
    public record DetectionResult(
        BigDecimal anomalyScore,           // 异常分数 [0, 1]
        String anomalyType,                 // 异常类型标签
        List<FeatureContribution> contributions, // 特征贡献度
        String featureVector,               // JSON格式特征向量
        String description                  // 人类可读描述
    ) {}

    public record FeatureContribution(
        String feature,
        double score,
        double contribution
    ) {}

    private static final String[] FEATURE_NAMES = {
        "签到时间偏移均值", "签到时间偏移标准差", "使用时长均值", "使用时长方差",
        "设备熵值", "IP熵值", "取消率", "NoShow率",
        "信用分变化率", "工作日预约占比", "相邻预约间隔均值", "单日预约密度"
    };

    /**
     * 对一批用户执行异常检测
     * @param features Map<userId, double[12]>
     * @return Map<userId, DetectionResult>
     */
    public Map<Long, DetectionResult> detect(Map<Long, double[]> features) {
        if (features.isEmpty()) return Collections.emptyMap();

        List<Long> userIds = new ArrayList<>(features.keySet());
        int N = userIds.size();

        // 1. 计算每个特征维度的 median 和 MAD
        double[][] transposed = transpose(features, userIds); // [12][N]
        double[] medians = new double[FEATURE_COUNT];
        double[] mads = new double[FEATURE_COUNT];
        for (int j = 0; j < FEATURE_COUNT; j++) {
            double[] col = transposed[j];
            Arrays.sort(col);
            medians[j] = median(col);
            mads[j] = mad(col, medians[j]);
        }

        // 2. 对每个用户计算 modified z-scores 和综合异常分数
        Map<Long, DetectionResult> results = new LinkedHashMap<>();
        double[] rawScores = new double[N]; // 用于百分位归一化

        double[][] mzScores = new double[N][FEATURE_COUNT];
        for (int i = 0; i < N; i++) {
            Long userId = userIds.get(i);
            double[] fv = features.get(userId);
            double[] mz = new double[FEATURE_COUNT];
            double weightedSum = 0;
            double totalWeight = 0;

            for (int j = 0; j < FEATURE_COUNT; j++) {
                if (mads[j] > 1e-9) {
                    mz[j] = MAD_SCALE * (fv[j] - medians[j]) / mads[j];
                } else {
                    mz[j] = 0; // MAD为零表示所有值相同，无异常
                }
                weightedSum += FEATURE_WEIGHTS[j] * Math.abs(mz[j]);
                totalWeight += FEATURE_WEIGHTS[j];
            }
            rawScores[i] = totalWeight > 0 ? weightedSum / totalWeight : 0;
            mzScores[i] = mz;
        }

        // 3. 百分位归一化到 [0, 1]
        double[] sortedScores = rawScores.clone();
        Arrays.sort(sortedScores);
        double p95 = percentile(sortedScores, 0.95);
        double p65 = percentile(sortedScores, 0.65);

        for (int i = 0; i < N; i++) {
            Long userId = userIds.get(i);
            double[] fv = features.get(userId);
            double[] mz = mzScores[i];

            // 归一化：将原始分映射到 [0, 1]
            BigDecimal anomalyScore;
            if (p95 > 1e-9) {
                double normalized = Math.min(1.0, rawScores[i] / p95);
                anomalyScore = BigDecimal.valueOf(normalized).setScale(4, RoundingMode.HALF_UP);
            } else {
                anomalyScore = BigDecimal.ZERO;
            }

            // 4. 计算特征贡献度
            List<FeatureContribution> contributions = computeContributions(mz);

            // 5. 异常类型分类
            String anomalyType = classifyAnomaly(fv, mz, medians, sortedScores, N);

            // 6. 构建特征向量JSON
            String featureVector = buildFeatureVectorJson(fv);

            // 7. 生成描述
            String description = buildDescription(anomalyType, anomalyScore, contributions);

            results.put(userId, new DetectionResult(
                anomalyScore, anomalyType, contributions, featureVector, description));
        }

        log.info("异常检测完成: {}个用户, p65={}, p95={}",
            N, String.format("%.4f", p65), String.format("%.4f", p95));
        return results;
    }

    // ==================== 统计计算 ====================

    private double[][] transpose(Map<Long, double[]> features, List<Long> userIds) {
        double[][] t = new double[FEATURE_COUNT][userIds.size()];
        for (int i = 0; i < userIds.size(); i++) {
            double[] fv = features.get(userIds.get(i));
            for (int j = 0; j < FEATURE_COUNT; j++) {
                t[j][i] = fv[j];
            }
        }
        return t;
    }

    private double median(double[] sorted) {
        int n = sorted.length;
        if (n % 2 == 1) return sorted[n / 2];
        return (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0;
    }

    /** Median Absolute Deviation */
    private double mad(double[] sorted, double median) {
        double[] absDeviations = new double[sorted.length];
        for (int i = 0; i < sorted.length; i++) {
            absDeviations[i] = Math.abs(sorted[i] - median);
        }
        Arrays.sort(absDeviations);
        return median(absDeviations);
    }

    private double percentile(double[] sorted, double p) {
        int idx = (int) Math.ceil(p * sorted.length) - 1;
        return sorted[Math.max(0, Math.min(idx, sorted.length - 1))];
    }

    // ==================== 特征贡献 ====================

    private List<FeatureContribution> computeContributions(double[] mz) {
        double total = 0;
        double[] absMz = new double[FEATURE_COUNT];
        for (int j = 0; j < FEATURE_COUNT; j++) {
            absMz[j] = Math.abs(mz[j]) * FEATURE_WEIGHTS[j];
            total += absMz[j];
        }

        List<FeatureContribution> result = new ArrayList<>();
        for (int j = 0; j < FEATURE_COUNT; j++) {
            double contribution = total > 1e-9 ? absMz[j] / total : 0;
            result.add(new FeatureContribution(FEATURE_NAMES[j],
                Math.round(mz[j] * 100.0) / 100.0,  // rounded z-score
                Math.round(contribution * 1000.0) / 1000.0));  // rounded contribution
        }

        // 按贡献度降序排列
        result.sort((a, b) -> Double.compare(b.contribution, a.contribution));
        return result;
    }

    // ==================== 异常分类 ====================

    /**
     * 异常类型分类：
     * A类-代签嫌疑: 设备熵和IP熵的z-score都 > 2.0
     * B类-幽灵学习: 使用时长均值 < P10 且 单日密度 > P90
     * C类-异常时段: 签到时间偏移z-score > 2.0
     * D类-信用劣化: 信用变化率z-score > 1.5 且当前信用分 < 60
     * Fallback: MULTI_FACTOR
     */
    private String classifyAnomaly(double[] fv, double[] mz, double[] medians,
                                   double[] sortedScores, int N) {
        // A类: 代签嫌疑
        if (Math.abs(mz[4]) > 2.0 && Math.abs(mz[5]) > 2.0) {
            return "PROXY_SUSPECT";
        }

        // B类: 幽灵学习 — 使用时长极低 + 单日密度极高
        if (fv[2] < medians[2] * 0.3 && mz[11] > 1.5) {
            return "GHOST_OCCUPY";
        }

        // D类: 信用劣化
        if (Math.abs(mz[8]) > 1.5 && fv[8] > 1.0) { // creditChangeRate > 1.0/day
            return "CREDIT_DECLINE";
        }

        // C类: 异常时段
        if (Math.abs(mz[0]) > 2.0 && Math.abs(mz[1]) > 1.5) {
            return "ABNORMAL_TIME";
        }

        // 综合异常
        return "MULTI_FACTOR";
    }

    // ==================== 辅助方法 ====================

    private String buildFeatureVectorJson(double[] fv) {
        StringBuilder sb = new StringBuilder("{");
        for (int j = 0; j < FEATURE_COUNT; j++) {
            if (j > 0) sb.append(",");
            sb.append("\"F").append(j + 1).append("\":").append(String.format("%.4f", fv[j]));
        }
        sb.append("}");
        return sb.toString();
    }

    private String buildDescription(String anomalyType, BigDecimal score,
                                     List<FeatureContribution> contributions) {
        String typeDesc = switch (anomalyType) {
            case "PROXY_SUSPECT" -> "代签嫌疑：设备/IP熵值异常偏高，可能存在他人代签到行为";
            case "GHOST_OCCUPY" -> "幽灵占座嫌疑：使用时长极低但预约密度高，可能存在恶意占座行为";
            case "ABNORMAL_TIME" -> "异常时段：签到时间偏移显著偏离正常范围";
            case "CREDIT_DECLINE" -> "信用劣化：信用分下降速率异常";
            case "MULTI_FACTOR" -> "多因素异常：存在多个维度的行为异常";
            default -> "未知异常";
        };

        // 附加Top3贡献特征
        if (contributions != null && !contributions.isEmpty()) {
            StringBuilder sb = new StringBuilder(typeDesc);
            sb.append(" | Top特征: ");
            int count = 0;
            for (FeatureContribution fc : contributions) {
                if (fc.contribution > 0.1 && count < 3) {
                    if (count > 0) sb.append(", ");
                    sb.append(fc.feature).append("(")
                        .append(String.format("%.0f%%", fc.contribution * 100)).append(")");
                    count++;
                }
            }
            return sb.toString();
        }
        return typeDesc;
    }
}
