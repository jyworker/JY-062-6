package com.ddz.anticheat;

import java.util.List;

public class TimingAnalyzer {

    private static final long MIN_HUMAN_INTERVAL_MS = 800;
    private static final long MAX_HUMAN_INTERVAL_MS = 60000;
    private static final double CV_THRESHOLD_LOW = 0.15;
    private static final double RAPID_PLAY_RATIO_THRESHOLD = 0.5;
    private static final int MIN_SAMPLES = 5;

    public static AnalysisResult analyze(List<Long> intervals) {
        AnalysisResult result = new AnalysisResult();
        result.setDimension("出牌时间间隔分析");

        if (intervals == null || intervals.size() < MIN_SAMPLES) {
            result.setScore(0);
            result.setRiskLevel("数据不足");
            result.addDetail("样本数量: " + (intervals == null ? 0 : intervals.size()) + ", 需要至少 " + MIN_SAMPLES + " 个样本");
            return result;
        }

        double mean = calculateMean(intervals);
        double stdDev = calculateStdDev(intervals, mean);
        double cv = mean > 0 ? stdDev / mean : 0;

        long rapidCount = intervals.stream().filter(i -> i < MIN_HUMAN_INTERVAL_MS).count();
        double rapidRatio = (double) rapidCount / intervals.size();

        long timeoutCount = intervals.stream().filter(i -> i > MAX_HUMAN_INTERVAL_MS).count();
        double timeoutRatio = (double) timeoutCount / intervals.size();

        double score = 0;

        if (cv < CV_THRESHOLD_LOW && cv > 0) {
            double cvScore = Math.min(40, (CV_THRESHOLD_LOW - cv) / CV_THRESHOLD_LOW * 40);
            score += cvScore;
            result.addDetail(String.format("变异系数(CV)异常低: %.4f (阈值: %.2f), 可能是机器人操作", cv, CV_THRESHOLD_LOW));
        } else {
            result.addDetail(String.format("变异系数(CV): %.4f (正常范围)", cv));
        }

        if (rapidRatio > RAPID_PLAY_RATIO_THRESHOLD) {
            double rapidScore = Math.min(35, rapidRatio * 35);
            score += rapidScore;
            result.addDetail(String.format("快速出牌比例异常: %.2f%% (阈值: %.2f%%), 可能使用自动化脚本",
                    rapidRatio * 100, RAPID_PLAY_RATIO_THRESHOLD * 100));
        } else {
            result.addDetail(String.format("快速出牌比例: %.2f%% (正常)", rapidRatio * 100));
        }

        if (mean > 0 && mean < 1500) {
            score += 15;
            result.addDetail(String.format("平均出牌间隔过短: %.0fms, 正常玩家通常 > 1500ms", mean));
        } else {
            result.addDetail(String.format("平均出牌间隔: %.0fms", mean));
        }

        if (timeoutRatio > 0.8) {
            score += 10;
            result.addDetail(String.format("超时出牌比例异常高: %.2f%%, 可能是挂机或代理操作", timeoutRatio * 100));
        }

        result.setScore(Math.min(100, score));
        result.setRiskLevel(determineRiskLevel(result.getScore()));
        result.addDetail(String.format("统计摘要: 样本数=%d, 均值=%.0fms, 标准差=%.0fms, 最小=%dms, 最大=%dms",
                intervals.size(), mean, stdDev,
                intervals.stream().min(Long::compare).orElse(0L),
                intervals.stream().max(Long::compare).orElse(0L)));

        return result;
    }

    private static double calculateMean(List<Long> values) {
        return values.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private static double calculateStdDev(List<Long> values, double mean) {
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average().orElse(0);
        return Math.sqrt(variance);
    }

    private static String determineRiskLevel(double score) {
        if (score >= 70) return "高风险";
        if (score >= 40) return "中风险";
        if (score >= 15) return "低风险";
        return "正常";
    }

    public static class AnalysisResult {
        private String dimension;
        private double score;
        private String riskLevel;
        private java.util.List<String> details = new java.util.ArrayList<>();

        public String getDimension() { return dimension; }
        public void setDimension(String dimension) { this.dimension = dimension; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public String getRiskLevel() { return riskLevel; }
        public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
        public java.util.List<String> getDetails() { return details; }
        public void setDetails(java.util.List<String> details) { this.details = details; }
        public void addDetail(String detail) { this.details.add(detail); }
    }
}
