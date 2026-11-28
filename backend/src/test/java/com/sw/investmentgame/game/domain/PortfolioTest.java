package com.sw.investmentgame.game.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioTest {
    @Test
    void valuesAllPositionsAtCurrentPricesInCatalogOrder() {
        var state = GameTrading.execute(start(), "2", "buy", 100);
        state = GameTrading.execute(state, "1", "buy", 200);
        state = GameMonthly.advance(state, 1, Map.of("1", 11_000L, "2", 18_000L));

        var portfolio = Portfolio.evaluate(state);
        assertThat(portfolio.cash()).isEqualTo(6_000_000);
        assertThat(portfolio.holdingsValue()).isEqualByComparingTo("4000000");
        assertThat(portfolio.totalAssets()).isEqualByComparingTo("10000000");
        assertThat(portfolio.returnRate()).isZero();
        assertThat(portfolio.holdingsProfit()).isZero();
        assertThat(portfolio.cashAllocation()).isEqualByComparingTo("60");
        assertThat(portfolio.holdings()).extracting(Portfolio.Holding::assetId).containsExactly("1", "2");
        var first = portfolio.holdings().getFirst();
        assertThat(first.valuation()).isEqualByComparingTo("2200000");
        assertThat(first.profit()).isEqualByComparingTo("200000");
        assertThat(first.returnRate()).isEqualByComparingTo("10");
        assertThat(first.allocation()).isEqualByComparingTo("22");
        var second = portfolio.holdings().getLast();
        assertThat(second.profit()).isEqualByComparingTo("-200000");
        assertThat(second.returnRate()).isEqualByComparingTo("-10");
        assertThat(second.allocation()).isEqualByComparingTo("18");
    }

    @Test
    void keepsRealizedLossInTotalReturnAfterSellingLastShare() {
        var state = GameTrading.execute(start(), "1", "buy", 1_000);
        assertThat(Portfolio.evaluate(state).cashAllocation()).isZero();
        state = GameMonthly.advance(state, 1, Map.of("1", 8_765L, "2", 20_000L));
        state = GameTrading.execute(state, "1", "sell", 1_000);

        var portfolio = Portfolio.evaluate(state);
        assertThat(portfolio.holdings()).isEmpty();
        assertThat(portfolio.holdingsProfit()).isZero();
        assertThat(portfolio.totalAssets()).isEqualByComparingTo("8765000");
        assertThat(portfolio.returnRate()).isEqualByComparingTo("-12.35");
        assertThat(portfolio.cashAllocation()).isEqualByComparingTo("100");
    }

    @Test
    void usesFractionalAveragePriceBeforeRoundingAfterPartialSale() {
        var state = GameTrading.execute(start(), "1", "buy", 2);
        state = GameMonthly.advance(state, 1, Map.of("1", 12_000L, "2", 20_000L));
        state = GameTrading.execute(state, "1", "buy", 1);
        state = GameTrading.execute(state, "1", "sell", 2);

        var portfolio = Portfolio.evaluate(state);
        var holding = portfolio.holdings().getFirst();
        assertThat(holding.averagePrice()).isEqualByComparingTo(state.positions().get("1").averagePrice());
        assertThat(holding.profit()).isEqualByComparingTo("1333");
        assertThat(holding.returnRate()).isEqualByComparingTo("12.50");
        assertThat(portfolio.returnRate()).isEqualByComparingTo("0.04");
    }

    @Test
    void valuesHoldingsEvenWhenPriceTimesQuantityExceedsLongRange() {
        var state = GameTrading.execute(start(), "1", "buy", 2);
        state = GameMonthly.advance(state, 1, Map.of("1", Long.MAX_VALUE, "2", 20_000L));
        var portfolio = Portfolio.evaluate(state);
        assertThat(portfolio.holdingsValue()).isEqualByComparingTo("18446744073709551614");
        assertThat(portfolio.totalAssets()).isEqualByComparingTo("18446744073719531614");
    }

    private static GameProgress start() {
        return GameProgress.start(new GameFactory(UUID::randomUUID, () -> 1L).create(),
                List.of(new AssetCatalogItem(1, "A", "종목 A", "기술", 10_000),
                        new AssetCatalogItem(2, "B", "종목 B", "ETF", 20_000)),
                List.of());
    }
}
