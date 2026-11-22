package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;

public record LeaderboardEntry(
        int rank,
        String nickname,
        int totalAssets,
        BigDecimal returnRate) {
}
