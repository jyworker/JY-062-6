package com.ddz.anticheat;

import com.ddz.common.Card;

import java.util.ArrayList;
import java.util.List;

public class BehaviorRecord {

    private String playerId;
    private String playerName;
    private List<ActionEvent> actionEvents = new ArrayList<>();
    private List<BidEvent> bidEvents = new ArrayList<>();
    private List<GameOutcome> gameOutcomes = new ArrayList<>();
    private List<Long> playIntervals = new ArrayList<>();

    private long lastActionTimestamp = 0;

    public BehaviorRecord() {}

    public BehaviorRecord(String playerId, String playerName) {
        this.playerId = playerId;
        this.playerName = playerName;
    }

    public void recordAction(String actionType) {
        long now = System.currentTimeMillis();
        if (lastActionTimestamp > 0 && "PLAY".equals(actionType)) {
            long interval = now - lastActionTimestamp;
            playIntervals.add(interval);
        }
        lastActionTimestamp = now;
        actionEvents.add(new ActionEvent(actionType, now));
    }

    public void recordBid(int bidScore, int handStrength) {
        bidEvents.add(new BidEvent(bidScore, handStrength, System.currentTimeMillis()));
    }

    public void recordGameOutcome(boolean won, boolean isLandlord, int scoreChange, int totalGamesPlayed) {
        gameOutcomes.add(new GameOutcome(won, isLandlord, scoreChange, totalGamesPlayed, System.currentTimeMillis()));
    }

    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }
    public List<ActionEvent> getActionEvents() { return actionEvents; }
    public void setActionEvents(List<ActionEvent> actionEvents) { this.actionEvents = actionEvents; }
    public List<BidEvent> getBidEvents() { return bidEvents; }
    public void setBidEvents(List<BidEvent> bidEvents) { this.bidEvents = bidEvents; }
    public List<GameOutcome> getGameOutcomes() { return gameOutcomes; }
    public void setGameOutcomes(List<GameOutcome> gameOutcomes) { this.gameOutcomes = gameOutcomes; }
    public List<Long> getPlayIntervals() { return playIntervals; }
    public void setPlayIntervals(List<Long> playIntervals) { this.playIntervals = playIntervals; }
    public long getLastActionTimestamp() { return lastActionTimestamp; }
    public void setLastActionTimestamp(long lastActionTimestamp) { this.lastActionTimestamp = lastActionTimestamp; }

    public static class ActionEvent {
        private String actionType;
        private long timestamp;

        public ActionEvent() {}

        public ActionEvent(String actionType, long timestamp) {
            this.actionType = actionType;
            this.timestamp = timestamp;
        }

        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    public static class BidEvent {
        private int bidScore;
        private int handStrength;
        private long timestamp;

        public BidEvent() {}

        public BidEvent(int bidScore, int handStrength, long timestamp) {
            this.bidScore = bidScore;
            this.handStrength = handStrength;
            this.timestamp = timestamp;
        }

        public int getBidScore() { return bidScore; }
        public void setBidScore(int bidScore) { this.bidScore = bidScore; }
        public int getHandStrength() { return handStrength; }
        public void setHandStrength(int handStrength) { this.handStrength = handStrength; }
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    public static class GameOutcome {
        private boolean won;
        private boolean isLandlord;
        private int scoreChange;
        private int totalGamesPlayed;
        private long timestamp;

        public GameOutcome() {}

        public GameOutcome(boolean won, boolean isLandlord, int scoreChange, int totalGamesPlayed, long timestamp) {
            this.won = won;
            this.isLandlord = isLandlord;
            this.scoreChange = scoreChange;
            this.totalGamesPlayed = totalGamesPlayed;
            this.timestamp = timestamp;
        }

        public boolean isWon() { return won; }
        public void setWon(boolean won) { this.won = won; }
        public boolean isLandlord() { return isLandlord; }
        public void setLandlord(boolean landlord) { isLandlord = landlord; }
        public int getScoreChange() { return scoreChange; }
        public void setScoreChange(int scoreChange) { this.scoreChange = scoreChange; }
        public int getTotalGamesPlayed() { return totalGamesPlayed; }
        public void setTotalGamesPlayed(int totalGamesPlayed) { this.totalGamesPlayed = totalGamesPlayed; }
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }
}
