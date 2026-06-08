package com.ddz.anticheat;

import com.ddz.common.Card;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class HandStrengthEvaluator {

    public static int evaluate(List<Card> hand) {
        if (hand == null || hand.isEmpty()) return 0;

        int score = 0;

        Map<Integer, Long> counts = hand.stream()
                .collect(Collectors.groupingBy(Card::getValue, Collectors.counting()));

        int bombCount = 0;
        int rocketBonus = 0;
        boolean hasSmallJoker = false;
        boolean hasBigJoker = false;

        for (Card card : hand) {
            if (card == Card.B) hasBigJoker = true;
            if (card == Card.S) hasSmallJoker = true;
        }

        if (hasSmallJoker && hasBigJoker) {
            rocketBonus = 10;
            score += 10;
        } else {
            if (hasBigJoker) score += 6;
            if (hasSmallJoker) score += 4;
        }

        for (Map.Entry<Integer, Long> entry : counts.entrySet()) {
            int value = entry.getKey();
            long count = entry.getValue();

            if (count == 4) {
                bombCount++;
                score += 8;
            } else if (count == 3) {
                score += 4;
            } else if (count == 2) {
                score += 1;
            }

            if (value >= Card.A.getValue()) {
                score += 3;
            } else if (value >= Card.K.getValue()) {
                score += 2;
            } else if (value >= Card.Q.getValue()) {
                score += 1;
            }
        }

        score += bombCount * 3;

        int pairCount = (int) counts.values().stream().filter(c -> c == 2).count();
        if (pairCount >= 3) score += 2;

        int trioCount = (int) counts.values().stream().filter(c -> c >= 3).count();
        if (trioCount >= 2) score += 2;

        return Math.min(score, 50);
    }

    public static String strengthLevel(int score) {
        if (score >= 30) return "极强";
        if (score >= 20) return "强";
        if (score >= 12) return "中等";
        if (score >= 6) return "弱";
        return "极弱";
    }
}
