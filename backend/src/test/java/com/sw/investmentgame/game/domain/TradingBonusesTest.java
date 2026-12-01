package com.sw.investmentgame.game.domain;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class TradingBonusesTest {
    @Test
    void bonusesFollowFirstPurchaseAndUninterruptedOwnership() {
        var state = EventChainTest.initial(1);
        String id = state.assets().getFirst().id();
        var prices = state.assets().stream().collect(java.util.stream.Collectors.toMap(GameProgress.Asset::id, a -> 10_000L));
        var holding = GameTrading.execute(state, id, "buy", 4);
        assertThat(TradingBonuses.watchBonus(holding, 1000)).isZero();
        assertThat(TradingBonuses.adjustPrices(holding, prices).get(id)).isEqualTo(10_050);
        var second = GameMonthly.advance(holding, 1, prices);
        assertThat(TradingBonuses.watchBonus(second, 1000)).isEqualTo(5);
        var third = GameMonthly.advance(second, 2, prices);
        var partialSale = GameTrading.execute(third, id, "sell", 2);
        assertThat(TradingBonuses.adjustPrices(partialSale, prices).get(id)).isEqualTo(10_050);
        var sold = GameTrading.execute(partialSale, id, "sell", 2);
        var reentered = GameTrading.execute(sold, id, "buy", 1);
        assertThat(TradingBonuses.adjustPrices(reentered, prices).get(id)).isEqualTo(10_000);
    }
}
