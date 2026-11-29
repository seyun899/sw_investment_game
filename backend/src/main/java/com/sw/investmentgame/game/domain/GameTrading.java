package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

import static com.sw.investmentgame.game.domain.TradeException.Reason.*;

public final class GameTrading {

    private GameTrading() {
    }

    public static GameProgress execute(GameProgress state, String assetId, String side, int quantity) {
        state = MonthlySettlement.ensure(state);
        if (state.dantaSession() != null) {
            throw new TradeException(INVALID_TRADE, "단타 진행 중에는 일반 주식 거래를 할 수 없습니다.");
        }
        if (assetId == null || assetId.isBlank() || !("buy".equals(side) || "sell".equals(side)) || quantity <= 0) {
            throw new TradeException(INVALID_TRADE, "종목, 거래 방향과 양의 정수 수량이 필요합니다.");
        }
        if (state.status() != GameStatus.PLAYING) {
            throw new TradeException(GAME_FINISHED, "종료된 게임에서는 거래할 수 없습니다.");
        }
        var asset = state.assets().stream().filter(item -> item.id().equals(assetId)).findFirst()
                .orElseThrow(() -> new TradeException(ASSET_NOT_FOUND, "게임의 종목을 찾을 수 없습니다."));
        if (asset.price() <= 0 || state.cash() < 0) {
            throw new TradeException(INVALID_GAME_STATE, "게임의 현금 또는 종목 가격이 올바르지 않습니다.");
        }
        var positions = new HashMap<>(state.positions());
        var position = positions.get(assetId);
        if (position != null && (position.quantity() <= 0 || position.averagePrice() == null
                || position.averagePrice().signum() <= 0)) {
            throw new TradeException(INVALID_GAME_STATE, "보유 자산 정보가 올바르지 않습니다.");
        }
        try {
            long amount = Math.multiplyExact(asset.price(), (long) quantity);
            long cash;
            if ("buy".equals(side)) {
                if (amount > state.cash()) {
                    throw new TradeException(INSUFFICIENT_CASH, "잔액이 부족합니다.");
                }
                int oldQuantity = position == null ? 0 : position.quantity();
                int nextQuantity = Math.addExact(oldQuantity, quantity);
                BigDecimal oldCost = position == null ? BigDecimal.ZERO
                        : position.averagePrice().multiply(BigDecimal.valueOf(oldQuantity));
                BigDecimal averagePrice = oldCost.add(BigDecimal.valueOf(amount))
                        .divide(BigDecimal.valueOf(nextQuantity), MathContext.DECIMAL128);
                positions.put(assetId, new GameProgress.Position(nextQuantity, averagePrice));
                cash = state.cash() - amount;
            } else {
                if (position == null || quantity > position.quantity()) {
                    throw new TradeException(INSUFFICIENT_HOLDINGS, "보유 수량이 부족합니다.");
                }
                if (quantity == position.quantity()) {
                    positions.remove(assetId);
                } else {
                    positions.put(assetId, new GameProgress.Position(position.quantity() - quantity, position.averagePrice()));
                }
                cash = Math.addExact(state.cash(), amount);
            }
            var trades = new ArrayList<GameProgress.Trade>();
            trades.add(new GameProgress.Trade(UUID.randomUUID().toString(), state.currentMonth(), assetId,
                    side, quantity, asset.price(), amount));
            trades.addAll(state.trades());
            return new GameProgress(state.schemaVersion(), state.currentMonth(), state.totalMonths(),
                    state.initialCash(), cash, state.status(), state.assets(), positions, state.histories(), trades,
                    state.performanceHistory(), state.marketEvent(), state.eventHistory(), state.dantaUsesMonth(), state.dantaSession(),
                    state.pendingAugments(), state.activeAugments(), state.newsTriggerCount(),
                    "sell".equals(side) ? MonthlySettlement.recordRealized(state.settlementBook(),
                            BigDecimal.valueOf(asset.price()).subtract(position.averagePrice()).multiply(BigDecimal.valueOf(quantity)))
                            : state.settlementBook());
        } catch (ArithmeticException exception) {
            throw new TradeException(INVALID_TRADE_AMOUNT, "거래 금액 또는 보유 수량이 허용 범위를 초과했습니다.");
        }
    }
}
