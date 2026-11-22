package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record GameResult(UUID gameId, String nickname, int totalAssets, BigDecimal returnRate) {
}
