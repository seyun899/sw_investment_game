package com.sw.investmentgame.game.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class MonthlyPerformanceTest {

    @Test
    void recordsMonthlyCashHoldingsTotalAssetsAndReturnRate() {
        Game game = new GameFactory().create();
        List<AssetCatalogItem> catalog = List.of(
                new AssetCatalogItem(1, "CSME", "코스모 에너지", "에너지", 100_000L, new BigDecimal("-10.00"), new BigDecimal("20.00"))
        );

        GameProgress month1 = GameProgress.start(game, catalog);
        assertEquals(1, month1.performanceHistory().size());
        assertEquals(10_000_000L, month1.performanceHistory().get(0).cash());
        assertEquals(BigDecimal.ZERO, month1.performanceHistory().get(0).holdingsValue());
        assertEquals(BigDecimal.valueOf(10_000_000L), month1.performanceHistory().get(0).totalAssets());
        assertEquals(new BigDecimal("0.00"), month1.performanceHistory().get(0).returnRate());

        GameProgress afterBuy = GameTrading.execute(month1, "1", "buy", 10);
        GameProgress month2 = GameMonthly.advance(afterBuy, 1, Map.of("1", 120_000L));

        assertEquals(2, month2.performanceHistory().size());
        var second = month2.performanceHistory().get(1);
        assertEquals(2, second.month());
        assertEquals(9_000_000L, second.cash());
        assertEquals(BigDecimal.valueOf(1_200_000L), second.holdingsValue());
        assertEquals(BigDecimal.valueOf(10_200_000L), second.totalAssets());
        assertEquals(new BigDecimal("2.00"), second.returnRate());
    }
}