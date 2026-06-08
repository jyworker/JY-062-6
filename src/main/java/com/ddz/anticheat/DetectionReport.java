package com.ddz.anticheat;

import com.ddz.anticheat.RiskModel.RiskAssessment;
import com.ddz.anticheat.TimingAnalyzer.AnalysisResult;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DetectionReport {

    private String reportId;
    private String playerId;
    private String playerName;
    private long generatedAt;
    private double compositeRiskScore;
    private String riskLevel;
    private List<DimensionDetail> dimensionDetails = new ArrayList<>();
    private String recommendation;
    private ReviewStatus reviewStatus;
    private String reviewer;
    private String reviewComment;
    private long reviewTime;

    public enum ReviewStatus {
        PENDING, APPROVED, REJECTED, WHITELISTED
    }

    public static DetectionReport generate(String playerId, String playerName, RiskAssessment assessment) {
        DetectionReport report = new DetectionReport();
        report.reportId = "RPT-" + System.currentTimeMillis() + "-" + playerId.hashCode();
        report.playerId = playerId;
        report.playerName = playerName;
        report.generatedAt = System.currentTimeMillis();
        report.compositeRiskScore = assessment.getCompositeScore();
        report.riskLevel = assessment.getRiskLevel();
        report.reviewStatus = ReviewStatus.PENDING;

        if (assessment.getResults() != null) {
            for (AnalysisResult ar : assessment.getResults()) {
                DimensionDetail detail = new DimensionDetail();
                detail.dimension = ar.getDimension();
                detail.score = ar.getScore();
                detail.riskLevel = ar.getRiskLevel();
                detail.findings = new ArrayList<>(ar.getDetails());
                report.dimensionDetails.add(detail);
            }
        }

        report.recommendation = generateRecommendation(assessment);

        return report;
    }

    private static String generateRecommendation(RiskAssessment assessment) {
        String level = assessment.getRiskLevel();
        if (level.equals("高风险")) {
            return "建议立即限制该玩家参与游戏，并进行人工复核。如确认作弊，应封禁账号。";
        } else if (level.equals("中风险")) {
            return "建议对该玩家进行密切监控，增加检测频率，并安排人工复核。";
        } else if (level.equals("低风险")) {
            return "建议持续观察，暂不需要特殊处理。如后续风险升级，自动触发告警。";
        }
        return "该玩家行为正常，无需特殊处理。";
    }

    public String formatReport() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════════════════╗\n");
        sb.append("║           反作弊检测报告                          ║\n");
        sb.append("╚══════════════════════════════════════════════════╝\n\n");
        sb.append("报告编号: ").append(reportId).append("\n");
        sb.append("生成时间: ").append(sdf.format(new Date(generatedAt))).append("\n");
        sb.append("玩家ID:   ").append(playerId).append("\n");
        sb.append("玩家昵称: ").append(playerName).append("\n\n");

        sb.append("────────────── 风险评估总览 ──────────────\n");
        sb.append(String.format("综合风险评分: %.2f / 100\n", compositeRiskScore));
        sb.append("风险等级:     ").append(riskLevel).append("\n");
        sb.append("复核状态:     ").append(reviewStatus).append("\n\n");

        sb.append("────────────── 各维度分析详情 ──────────────\n");
        for (DimensionDetail detail : dimensionDetails) {
            sb.append("\n【").append(detail.dimension).append("】\n");
            sb.append(String.format("  维度评分: %.2f | 风险等级: %s\n", detail.score, detail.riskLevel));
            sb.append("  发现项:\n");
            for (String finding : detail.findings) {
                sb.append("    • ").append(finding).append("\n");
            }
        }

        sb.append("\n────────────── 处理建议 ──────────────\n");
        sb.append(recommendation).append("\n");

        if (reviewer != null) {
            sb.append("\n────────────── 人工复核记录 ──────────────\n");
            sb.append("复核人:   ").append(reviewer).append("\n");
            sb.append("复核时间: ").append(sdf.format(new Date(reviewTime))).append("\n");
            sb.append("复核结果: ").append(reviewStatus).append("\n");
            if (reviewComment != null) {
                sb.append("复核意见: ").append(reviewComment).append("\n");
            }
        }

        sb.append("\n══════════════════════════════════════════════════\n");
        return sb.toString();
    }

    public String getReportId() { return reportId; }
    public String getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public long getGeneratedAt() { return generatedAt; }
    public double getCompositeRiskScore() { return compositeRiskScore; }
    public String getRiskLevel() { return riskLevel; }
    public List<DimensionDetail> getDimensionDetails() { return dimensionDetails; }
    public String getRecommendation() { return recommendation; }
    public ReviewStatus getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getReviewer() { return reviewer; }
    public void setReviewer(String reviewer) { this.reviewer = reviewer; }
    public String getReviewComment() { return reviewComment; }
    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment; }
    public long getReviewTime() { return reviewTime; }
    public void setReviewTime(long reviewTime) { this.reviewTime = reviewTime; }

    public static class DimensionDetail {
        private String dimension;
        private double score;
        private String riskLevel;
        private List<String> findings = new ArrayList<>();

        public String getDimension() { return dimension; }
        public void setDimension(String dimension) { this.dimension = dimension; }
        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public String getRiskLevel() { return riskLevel; }
        public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
        public List<String> getFindings() { return findings; }
        public void setFindings(List<String> findings) { this.findings = findings; }
    }
}
