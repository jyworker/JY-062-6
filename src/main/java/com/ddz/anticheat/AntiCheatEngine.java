package com.ddz.anticheat;

import com.ddz.anticheat.RiskModel.RiskAssessment;
import com.ddz.anticheat.TimingAnalyzer.AnalysisResult;
import com.ddz.common.Card;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AntiCheatEngine {

    private static volatile AntiCheatEngine instance;

    private final Map<String, BehaviorRecord> behaviorRecords = new ConcurrentHashMap<>();
    private final Map<String, DetectionReport> flaggedPlayers = new ConcurrentHashMap<>();
    private final List<DetectionReport> reportHistory = Collections.synchronizedList(new ArrayList<>());
    private final WhitelistManager whitelistManager;
    private final RiskModel riskModel;

    private double flagThreshold = 40.0;

    private AntiCheatEngine() {
        this.whitelistManager = new WhitelistManager();
        this.riskModel = new RiskModel();
    }

    public static AntiCheatEngine getInstance() {
        if (instance == null) {
            synchronized (AntiCheatEngine.class) {
                if (instance == null) {
                    instance = new AntiCheatEngine();
                }
            }
        }
        return instance;
    }

    public void registerPlayer(String playerId, String playerName) {
        behaviorRecords.computeIfAbsent(playerId, id -> new BehaviorRecord(id, playerName));
    }

    public void recordPlayAction(String playerId) {
        BehaviorRecord record = getOrCreateRecord(playerId);
        record.recordAction("PLAY");
    }

    public void recordPassAction(String playerId) {
        BehaviorRecord record = getOrCreateRecord(playerId);
        record.recordAction("PASS");
    }

    public void recordBidAction(String playerId, int bidScore, List<Card> hand) {
        BehaviorRecord record = getOrCreateRecord(playerId);
        int handStrength = HandStrengthEvaluator.evaluate(hand);
        record.recordBid(bidScore, handStrength);
    }

    public void recordGameOutcome(String playerId, boolean won, boolean isLandlord, int scoreChange) {
        BehaviorRecord record = getOrCreateRecord(playerId);
        int totalGames = record.getGameOutcomes().size() + 1;
        record.recordGameOutcome(won, isLandlord, scoreChange, totalGames);
        checkAndFlag(playerId);
    }

    public DetectionReport runFullAnalysis(String playerId) {
        BehaviorRecord record = behaviorRecords.get(playerId);
        if (record == null) return null;

        if (whitelistManager.isWhitelisted(playerId)) {
            DetectionReport report = DetectionReport.generate(playerId, record.getPlayerName(),
                    new RiskAssessment());
            return report;
        }

        List<AnalysisResult> results = new ArrayList<>();

        AnalysisResult timingResult = TimingAnalyzer.analyze(record.getPlayIntervals());
        results.add(timingResult);

        AnalysisResult biddingResult = BiddingAnalyzer.analyze(record.getBidEvents());
        results.add(biddingResult);

        AnalysisResult winRateResult = WinRateAnalyzer.analyze(record.getGameOutcomes());
        results.add(winRateResult);

        RiskAssessment assessment = riskModel.assess(results);

        DetectionReport report = DetectionReport.generate(playerId, record.getPlayerName(), assessment);
        return report;
    }

    private void checkAndFlag(String playerId) {
        BehaviorRecord record = behaviorRecords.get(playerId);
        if (record == null) return;

        if (whitelistManager.isWhitelisted(playerId)) return;

        DetectionReport report = runFullAnalysis(playerId);

        if (report != null && report.getCompositeRiskScore() >= flagThreshold) {
            flaggedPlayers.put(playerId, report);
            reportHistory.add(report);
            System.out.println("\n[AntiCheat] ⚠️ 可疑行为检测! 玩家: " + record.getPlayerName()
                    + "(" + playerId + "), 综合风险评分: " + report.getCompositeRiskScore()
                    + ", 风险等级: " + report.getRiskLevel());
            System.out.println(report.formatReport());
        }
    }

    public boolean isFlagged(String playerId) {
        return flaggedPlayers.containsKey(playerId);
    }

    public DetectionReport getLatestReport(String playerId) {
        return flaggedPlayers.get(playerId);
    }

    public List<DetectionReport> getReportHistory() {
        return new ArrayList<>(reportHistory);
    }

    public List<DetectionReport> getReportsByRiskLevel(String riskLevel) {
        List<DetectionReport> filtered = new ArrayList<>();
        for (DetectionReport report : reportHistory) {
            if (riskLevel.equals(report.getRiskLevel())) {
                filtered.add(report);
            }
        }
        return filtered;
    }

    public Map<String, DetectionReport> getFlaggedPlayers() {
        return new HashMap<>(flaggedPlayers);
    }

    public void addToWhitelist(String playerId) {
        whitelistManager.addToWhitelist(playerId);
        flaggedPlayers.remove(playerId);
        System.out.println("[AntiCheat] 玩家 " + playerId + " 已加入白名单");
    }

    public void removeFromWhitelist(String playerId) {
        whitelistManager.removeFromWhitelist(playerId);
        System.out.println("[AntiCheat] 玩家 " + playerId + " 已从白名单移除");
    }

    public boolean isWhitelisted(String playerId) {
        return whitelistManager.isWhitelisted(playerId);
    }

    public Set<String> getWhitelist() {
        return whitelistManager.getWhitelist();
    }

    public void reviewReport(String playerId, String reviewer, DetectionReport.ReviewStatus status, String comment) {
        DetectionReport report = flaggedPlayers.get(playerId);
        if (report != null) {
            report.setReviewer(reviewer);
            report.setReviewStatus(status);
            report.setReviewComment(comment);
            report.setReviewTime(System.currentTimeMillis());

            if (status == DetectionReport.ReviewStatus.WHITELISTED) {
                addToWhitelist(playerId);
            }

            System.out.println("[AntiCheat] 报告已复核 - 玩家: " + playerId
                    + ", 复核人: " + reviewer
                    + ", 结果: " + status
                    + ", 意见: " + comment);
        }
    }

    public void printAllFlaggedSummary() {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║         反作弊检测 - 可疑玩家汇总               ║");
        System.out.println("╚══════════════════════════════════════════════════╝");

        if (flaggedPlayers.isEmpty()) {
            System.out.println("当前无可疑玩家。");
            return;
        }

        int idx = 1;
        for (Map.Entry<String, DetectionReport> entry : flaggedPlayers.entrySet()) {
            DetectionReport report = entry.getValue();
            System.out.println(String.format("%d. 玩家: %s(%s) | 风险评分: %.2f | 风险等级: %s | 复核状态: %s",
                    idx++, report.getPlayerName(), report.getPlayerId(),
                    report.getCompositeRiskScore(), report.getRiskLevel(), report.getReviewStatus()));
        }
        System.out.println("══════════════════════════════════════════════════\n");
    }

    public BehaviorRecord getBehaviorRecord(String playerId) {
        return behaviorRecords.get(playerId);
    }

    private BehaviorRecord getOrCreateRecord(String playerId) {
        return behaviorRecords.computeIfAbsent(playerId, id -> new BehaviorRecord(id, id));
    }

    public double getFlagThreshold() { return flagThreshold; }
    public void setFlagThreshold(double flagThreshold) { this.flagThreshold = flagThreshold; }
}
