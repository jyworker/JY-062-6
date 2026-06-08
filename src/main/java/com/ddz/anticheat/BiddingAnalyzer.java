package com.ddz.anticheat;

import com.ddz.anticheat.TimingAnalyzer.AnalysisResult;

import java.util.List;

public class BiddingAnalyzer {

    private static final double CORRELATION_THRESHOLD = 0.9;
    private static final double ANTI_CORRELATION_THRESHOLD = -0.7;
    private static final int MIN_BID_SAMPLES = 3;

    public static AnalysisResult analyze(List<BehaviorRecord.BidEvent> bidEvents) {
        AnalysisResult result = new AnalysisResult();
        result.setDimension("叫分策略与手牌强度相关性分析");

        if (bidEvents == null || bidEvents.size() < MIN_BID_SAMPLES) {
            result.setScore(0);
            result.setRiskLevel("数据不足");
            result.addDetail("叫分样本数量: " + (bidEvents == null ? 0 : bidEvents.size()) + ", 需要至少 " + MIN_BID_SAMPLES + " 个样本");
            return result;
        }

        double correlation = calculatePearsonCorrelation(bidEvents);

        double score = 0;

        if (correlation > CORRELATION_THRESHOLD) {
            double overCorrelation = (correlation - CORRELATION_THRESHOLD) / (1.0 - CORRELATION_THRESHOLD);
            score += overCorrelation * 50;
            result.addDetail(String.format("叫分与手牌强度过度正相关: r=%.4f (阈值: %.2f), 可能存在透视或信息泄露",
                    correlation, CORRELATION_THRESHOLD));
        } else if (correlation < ANTI_CORRELATION_THRESHOLD) {
            double antiCorrelation = (ANTI_CORRELATION_THRESHOLD - correlation) / (1.0 + ANTI_CORRELATION_THRESHOLD);
            score += antiCorrelation * 40;
            result.addDetail(String.format("叫分与手牌强度异常负相关: r=%.4f (阈值: %.2f), 可能存在故意输牌或配合行为",
                    correlation, ANTI_CORRELATION_THRESHOLD));
        } else {
            result.addDetail(String.format("叫分与手牌强度相关性: r=%.4f (正常范围)", correlation));
        }

        int alwaysBidMax = 0;
        int neverBid = 0;
        for (BehaviorRecord.BidEvent event : bidEvents) {
            if (event.getBidScore() == 3) alwaysBidMax++;
            if (event.getBidScore() == 0) neverBid++;
        }
        double alwaysBidMaxRatio = (double) alwaysBidMax / bidEvents.size();
        double neverBidRatio = (double) neverBid / bidEvents.size();

        if (alwaysBidMaxRatio > 0.7 && bidEvents.size() >= 5) {
            score += 20;
            result.addDetail(String.format("总是叫最高分比例: %.0f%%, 可能是机器人无差别叫分策略", alwaysBidMaxRatio * 100));
        }

        if (neverBidRatio > 0.8 && bidEvents.size() >= 5) {
            score += 15;
            result.addDetail(String.format("从不叫分比例: %.0f%%, 可能是消极游戏或挂机行为", neverBidRatio * 100));
        }

        int inconsistentBids = 0;
        for (BehaviorRecord.BidEvent event : bidEvents) {
            if (event.getHandStrength() >= 20 && event.getBidScore() == 0) {
                inconsistentBids++;
            }
            if (event.getHandStrength() <= 5 && event.getBidScore() >= 2) {
                inconsistentBids++;
            }
        }
        double inconsistentRatio = (double) inconsistentBids / bidEvents.size();
        if (inconsistentRatio > 0.4) {
            score += inconsistentRatio * 25;
            result.addDetail(String.format("叫分策略与手牌强度不一致比例: %.0f%%, 存在异常决策模式", inconsistentRatio * 100));
        }

        result.setScore(Math.min(100, score));
        result.setRiskLevel(determineRiskLevel(result.getScore()));

        result.addDetail(String.format("统计摘要: 叫分次数=%d, 平均叫分=%.1f, 平均手牌强度=%.1f",
                bidEvents.size(),
                bidEvents.stream().mapToInt(BehaviorRecord.BidEvent::getBidScore).average().orElse(0),
                bidEvents.stream().mapToInt(BehaviorRecord.BidEvent::getHandStrength).average().orElse(0)));

        return result;
    }

    private static double calculatePearsonCorrelation(List<BehaviorRecord.BidEvent> events) {
        int n = events.size();
        if (n < 2) return 0;

        double sumX = 0, sumY = 0;
        for (BehaviorRecord.BidEvent e : events) {
            sumX += e.getHandStrength();
            sumY += e.getBidScore();
        }
        double meanX = sumX / n;
        double meanY = sumY / n;

        double sumXY = 0, sumX2 = 0, sumY2 = 0;
        for (BehaviorRecord.BidEvent e : events) {
            double dx = e.getHandStrength() - meanX;
            double dy = e.getBidScore() - meanY;
            sumXY += dx * dy;
            sumX2 += dx * dx;
            sumY2 += dy * dy;
        }

        double denominator = Math.sqrt(sumX2 * sumY2);
        if (denominator == 0) return 0;
        return sumXY / denominator;
    }

    private static String determineRiskLevel(double score) {
        if (score >= 70) return "高风险";
        if (score >= 40) return "中风险";
        if (score >= 15) return "低风险";
        return "正常";
    }
}
