package com.ddz.anticheat;

import com.ddz.anticheat.TimingAnalyzer.AnalysisResult;

import java.util.List;

public class WinRateAnalyzer {

    private static final int ROLLING_WINDOW = 10;
    private static final double EXPECTED_WIN_RATE = 0.333;
    private static final double Z_SCORE_THRESHOLD = 2.5;
    private static final int MIN_GAMES = 5;

    public static AnalysisResult analyze(List<BehaviorRecord.GameOutcome> outcomes) {
        AnalysisResult result = new AnalysisResult();
        result.setDimension("胜率异常波动分析");

        if (outcomes == null || outcomes.size() < MIN_GAMES) {
            result.setScore(0);
            result.setRiskLevel("数据不足");
            result.addDetail("游戏场次: " + (outcomes == null ? 0 : outcomes.size()) + ", 需要至少 " + MIN_GAMES + " 场");
            return result;
        }

        double score = 0;

        long totalWins = outcomes.stream().filter(BehaviorRecord.GameOutcome::isWon).count();
        double overallWinRate = (double) totalWins / outcomes.size();
        double zScore = calculateZScore(totalWins, outcomes.size(), EXPECTED_WIN_RATE);

        result.addDetail(String.format("总体胜率: %.2f%% (%d胜/%d场), 期望胜率: %.2f%%",
                overallWinRate * 100, totalWins, outcomes.size(), EXPECTED_WIN_RATE * 100));
        result.addDetail(String.format("Z-score: %.2f (阈值: %.2f)", zScore, Z_SCORE_THRESHOLD));

        if (zScore > Z_SCORE_THRESHOLD) {
            double excessZ = (zScore - Z_SCORE_THRESHOLD) / Z_SCORE_THRESHOLD;
            score += Math.min(40, excessZ * 40);
            result.addDetail(String.format("胜率显著高于期望: Z-score=%.2f > %.2f, 可能有作弊行为", zScore, Z_SCORE_THRESHOLD));
        }

        if (outcomes.size() >= ROLLING_WINDOW) {
            double maxRollingWinRate = 0;
            double minRollingWinRate = 1.0;
            int maxRollingStart = 0;

            for (int i = 0; i <= outcomes.size() - ROLLING_WINDOW; i++) {
                long windowWins = 0;
                for (int j = i; j < i + ROLLING_WINDOW; j++) {
                    if (outcomes.get(j).isWon()) windowWins++;
                }
                double windowRate = (double) windowWins / ROLLING_WINDOW;
                if (windowRate > maxRollingWinRate) {
                    maxRollingWinRate = windowRate;
                    maxRollingStart = i;
                }
                if (windowRate < minRollingWinRate) {
                    minRollingWinRate = windowRate;
                }
            }

            double volatility = maxRollingWinRate - minRollingWinRate;
            result.addDetail(String.format("滑动窗口(%d场)最高胜率: %.0f%%, 最低胜率: %.0f%%, 波动幅度: %.0f%%",
                    ROLLING_WINDOW, maxRollingWinRate * 100, minRollingWinRate * 100, volatility * 100));

            if (maxRollingWinRate >= 0.9) {
                score += 25;
                result.addDetail(String.format("存在连续%d场中胜率达%.0f%%的异常区间(起始第%d场), 可能有短期作弊",
                        ROLLING_WINDOW, maxRollingWinRate * 100, maxRollingStart + 1));
            }

            if (volatility > 0.7) {
                score += 15;
                result.addDetail(String.format("胜率波动异常大: %.0f%%, 可能存在间歇性作弊", volatility * 100));
            }
        }

        long landlordGames = outcomes.stream().filter(BehaviorRecord.GameOutcome::isLandlord).count();
        long landlordWins = outcomes.stream().filter(o -> o.isLandlord() && o.isWon()).count();
        if (landlordGames >= 3) {
            double landlordWinRate = (double) landlordWins / landlordGames;
            if (landlordWinRate > 0.75) {
                score += 15;
                result.addDetail(String.format("地主胜率异常高: %.0f%% (%d/%d), 正常约50%%左右",
                        landlordWinRate * 100, landlordWins, landlordGames));
            }
        }

        long farmerGames = outcomes.size() - landlordGames;
        long farmerWins = totalWins - landlordWins;
        if (farmerGames >= 3) {
            double farmerWinRate = (double) farmerWins / farmerGames;
            if (farmerWinRate > 0.8) {
                score += 10;
                result.addDetail(String.format("农民胜率异常高: %.0f%% (%d/%d), 可能存在农民方串通",
                        farmerWinRate * 100, farmerWins, farmerGames));
            }
        }

        result.setScore(Math.min(100, score));
        result.setRiskLevel(determineRiskLevel(result.getScore()));
        return result;
    }

    private static double calculateZScore(long wins, int total, double expectedRate) {
        double observedRate = (double) wins / total;
        double se = Math.sqrt(expectedRate * (1 - expectedRate) / total);
        return se > 0 ? (observedRate - expectedRate) / se : 0;
    }

    private static String determineRiskLevel(double score) {
        if (score >= 70) return "高风险";
        if (score >= 40) return "中风险";
        if (score >= 15) return "低风险";
        return "正常";
    }
}
