package com.ddz.anticheat;

import com.ddz.anticheat.TimingAnalyzer.AnalysisResult;

import java.util.List;

public class RiskModel {

    private double timingWeight = 0.35;
    private double biddingWeight = 0.35;
    private double winRateWeight = 0.30;

    private double lowRiskThreshold = 15;
    private double mediumRiskThreshold = 40;
    private double highRiskThreshold = 70;

    public RiskAssessment assess(List<AnalysisResult> results) {
        RiskAssessment assessment = new RiskAssessment();

        double timingScore = 0, biddingScore = 0, winRateScore = 0;

        for (AnalysisResult result : results) {
            String dim = result.getDimension();
            if (dim != null) {
                if (dim.contains("时间间隔")) timingScore = result.getScore();
                else if (dim.contains("叫分策略")) biddingScore = result.getScore();
                else if (dim.contains("胜率")) winRateScore = result.getScore();
            }
        }

        double compositeScore = timingScore * timingWeight
                + biddingScore * biddingWeight
                + winRateScore * winRateWeight;

        int elevatedCount = 0;
        for (AnalysisResult result : results) {
            if (result.getScore() >= mediumRiskThreshold) {
                elevatedCount++;
            }
        }
        if (elevatedCount >= 2) {
            compositeScore = Math.min(100, compositeScore * 1.3);
        }

        assessment.setCompositeScore(Math.round(compositeScore * 100) / 100.0);
        assessment.setRiskLevel(classifyRisk(compositeScore));
        assessment.setTimingScore(timingScore);
        assessment.setBiddingScore(biddingScore);
        assessment.setWinRateScore(winRateScore);
        assessment.setResults(results);

        return assessment;
    }

    private String classifyRisk(double score) {
        if (score >= highRiskThreshold) return "高风险";
        if (score >= mediumRiskThreshold) return "中风险";
        if (score >= lowRiskThreshold) return "低风险";
        return "正常";
    }

    public static class RiskAssessment {
        private double compositeScore;
        private String riskLevel;
        private double timingScore;
        private double biddingScore;
        private double winRateScore;
        private List<AnalysisResult> results;

        public double getCompositeScore() { return compositeScore; }
        public void setCompositeScore(double compositeScore) { this.compositeScore = compositeScore; }
        public String getRiskLevel() { return riskLevel; }
        public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
        public double getTimingScore() { return timingScore; }
        public void setTimingScore(double timingScore) { this.timingScore = timingScore; }
        public double getBiddingScore() { return biddingScore; }
        public void setBiddingScore(double biddingScore) { this.biddingScore = biddingScore; }
        public double getWinRateScore() { return winRateScore; }
        public void setWinRateScore(double winRateScore) { this.winRateScore = winRateScore; }
        public List<AnalysisResult> getResults() { return results; }
        public void setResults(List<AnalysisResult> results) { this.results = results; }
    }

    public double getTimingWeight() { return timingWeight; }
    public void setTimingWeight(double timingWeight) { this.timingWeight = timingWeight; }
    public double getBiddingWeight() { return biddingWeight; }
    public void setBiddingWeight(double biddingWeight) { this.biddingWeight = biddingWeight; }
    public double getWinRateWeight() { return winRateWeight; }
    public void setWinRateWeight(double winRateWeight) { this.winRateWeight = winRateWeight; }
    public double getLowRiskThreshold() { return lowRiskThreshold; }
    public void setLowRiskThreshold(double lowRiskThreshold) { this.lowRiskThreshold = lowRiskThreshold; }
    public double getMediumRiskThreshold() { return mediumRiskThreshold; }
    public void setMediumRiskThreshold(double mediumRiskThreshold) { this.mediumRiskThreshold = mediumRiskThreshold; }
    public double getHighRiskThreshold() { return highRiskThreshold; }
    public void setHighRiskThreshold(double highRiskThreshold) { this.highRiskThreshold = highRiskThreshold; }
}
