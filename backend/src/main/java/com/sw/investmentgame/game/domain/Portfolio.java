package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public record Portfolio(long cash, BigDecimal holdingsValue, BigDecimal totalAssets,
        BigDecimal returnRate, BigDecimal holdingsProfit, BigDecimal cashAllocation, List<Holding> holdings) {

    public record Holding(String assetId, int quantity, BigDecimal averagePrice, BigDecimal valuation,
            BigDecimal profit, BigDecimal returnRate, BigDecimal allocation) {
    }

    public static Portfolio evaluate(GameProgress state) {
        var heldAssets = state.assets().stream().filter(asset -> state.positions().containsKey(asset.id())).toList();
        BigDecimal holdingsValue = heldAssets.stream()
                .map(asset -> valuation(asset.price(), state.positions().get(asset.id()).quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cash = BigDecimal.valueOf(state.cash());
        BigDecimal totalAssets = cash.add(holdingsValue);
        BigDecimal initialCash = BigDecimal.valueOf(state.initialCash());

        var holdings = new ArrayList<Holding>();
        BigDecimal holdingsProfit = BigDecimal.ZERO;
        for (var asset : heldAssets) {
            var position = state.positions().get(asset.id());
            BigDecimal value = valuation(asset.price(), position.quantity());
            BigDecimal priceDifference = BigDecimal.valueOf(asset.price()).subtract(position.averagePrice());
            BigDecimal profit = priceDifference.multiply(BigDecimal.valueOf(position.quantity()))
                    .setScale(0, RoundingMode.HALF_UP);
            holdingsProfit = holdingsProfit.add(profit);
            holdings.add(new Holding(asset.id(), position.quantity(), position.averagePrice(), value, profit,
                    percent(priceDifference, position.averagePrice()), percent(value, totalAssets)));
        }
        return new Portfolio(state.cash(), holdingsValue, totalAssets, percent(totalAssets.subtract(initialCash), initialCash),
                holdingsProfit, percent(cash, totalAssets), List.copyOf(holdings));
    }

    private static BigDecimal valuation(long price, int quantity) {
        return BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(quantity));
    }

    private static BigDecimal percent(BigDecimal amount, BigDecimal base) {
        return base.signum() == 0 ? BigDecimal.ZERO : amount.movePointRight(2).divide(base, 2, RoundingMode.HALF_UP);
    }
}
