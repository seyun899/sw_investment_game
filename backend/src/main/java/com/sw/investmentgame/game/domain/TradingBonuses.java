package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

final class TradingBonuses {
    private TradingBonuses() {}

    static long watchBonus(GameProgress state, long cash) {
        if (state.dantaUsesMonth() > 0 || state.trades().stream().anyMatch(t -> t.month() == state.currentMonth())) {
            return 0;
        }
        return halfPercent(cash, 1);
    }

    static Map<String, Long> adjustPrices(GameProgress state, Map<String, Long> prices) {
        var adjusted = new HashMap<>(prices);
        for (String id : state.positions().keySet()) {
            int firstBuy = 0;
            int heldSince = 0;
            int quantity = 0;
            for (var trade : state.trades().reversed()) {
                if (!id.equals(trade.assetId())) continue;
                if (trade.side().equalsIgnoreCase("buy")) {
                    if (firstBuy == 0) firstBuy = trade.month();
                    if (quantity == 0) heldSince = trade.month();
                    quantity += trade.quantity();
                } else {
                    quantity -= trade.quantity();
                }
            }
            int bonuses = firstBuy == state.currentMonth() ? 1 : 0;
            if (quantity > 0 && heldSince > 0 && state.currentMonth() - heldSince >= 2) bonuses++;
            long price = prices.get(id);
            adjusted.put(id, Math.addExact(price, halfPercent(price, bonuses)));
        }
        return adjusted;
    }

    private static long halfPercent(long value, int count) {
        return BigDecimal.valueOf(value).multiply(BigDecimal.valueOf(5L * count, 3))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
