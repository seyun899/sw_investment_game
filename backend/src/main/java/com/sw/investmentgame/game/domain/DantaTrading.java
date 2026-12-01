package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;

/** Domain rules for the isolated, intramonth day-trading account. */
public final class DantaTrading {
    private DantaTrading() {}

    public static GameProgress start(GameProgress state, String assetId, long budget, int quantity) {
        state = MonthlySettlement.ensure(state);
        if (state.status() != GameStatus.PLAYING || state.currentMonth() >= state.totalMonths())
            throw new TradeException(TradeException.Reason.GAME_FINISHED, "진행 중인 게임에서만 단타를 시작할 수 있습니다.");
        if (!state.pendingAugments().isEmpty())
            throw new TradeException(TradeException.Reason.AUGMENT_REQUIRED, "이번 달 일반 이벤트를 먼저 선택해 주세요.");
        if (state.dantaSession() != null) throw new TradeException(TradeException.Reason.INVALID_TRADE, "진행 중인 단타가 있습니다.");
        if (state.dantaUsesMonth() >= 2) throw new TradeException(TradeException.Reason.INVALID_TRADE, "이번 달 단타 기회를 모두 사용했습니다.");
        if (assetId == null || state.assets().stream().noneMatch(a -> a.id().equals(assetId)))
            throw new TradeException(TradeException.Reason.ASSET_NOT_FOUND, "게임의 종목을 찾을 수 없습니다.");
        if (budget <= 0 || budget > state.cash() || quantity <= 0)
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "시작 자금과 1회 거래 수량을 확인해 주세요.");
        return copy(state, state.cash() - budget, state.assets(), state.histories(), state.dantaUsesMonth() + 1,
                new GameProgress.DantaSession(assetId, budget, budget, quantity, 0));
    }

    public static GameProgress trade(GameProgress state, String side, long price) {
        var session = requireSession(state);
        if (!("buy".equals(side) || "sell".equals(side)) || price <= 0)
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "거래 정보가 올바르지 않습니다.");
        try {
            long amount = Math.multiplyExact(price, (long) session.unitQuantity());
            long cash = session.cash();
            int shares = session.shares();
            if ("buy".equals(side)) {
                if (amount > cash) throw new TradeException(TradeException.Reason.INSUFFICIENT_CASH, "단타 계좌 잔액이 부족합니다.");
                cash -= amount;
                shares = Math.addExact(shares, session.unitQuantity());
            } else {
                if (shares < session.unitQuantity()) throw new TradeException(TradeException.Reason.INSUFFICIENT_HOLDINGS, "단타 계좌 보유 수량이 부족합니다.");
                cash = Math.addExact(cash, amount);
                shares -= session.unitQuantity();
            }
            var next = new GameProgress.DantaSession(session.assetId(), session.initialCash(), cash, session.unitQuantity(), shares);
            return copy(state, state.cash(), state.assets(), state.histories(), state.dantaUsesMonth(), next);
        } catch (ArithmeticException e) {
            throw new TradeException(TradeException.Reason.INVALID_TRADE_AMOUNT, "단타 거래 금액이 너무 큽니다.");
        }
    }

    public static GameProgress finish(GameProgress original, long lastPrice) {
        GameProgress state = MonthlySettlement.ensure(original);
        var session = requireSession(state);
        if (lastPrice <= 0) throw new TradeException(TradeException.Reason.INVALID_TRADE, "종료 가격이 올바르지 않습니다.");
        try {
            long proceeds = Math.addExact(session.cash(), Math.multiplyExact(lastPrice, (long) session.shares()));
            long cash = Math.addExact(state.cash(), proceeds);
            var assets = state.assets().stream().map(asset -> {
                if (!asset.id().equals(session.assetId())) return asset;
                var old = state.histories().get(asset.id());
                long prior = old.size() > 1 ? old.get(old.size() - 2).price() : lastPrice;
                BigDecimal rate = BigDecimal.valueOf(lastPrice).subtract(BigDecimal.valueOf(prior))
                        .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(prior), MathContext.DECIMAL128);
                return new GameProgress.Asset(asset.id(), asset.symbol(), asset.name(), asset.category(), lastPrice,
                        rate, asset.minChangeRate(), asset.maxChangeRate());
            }).toList();
            var histories = new HashMap<>(state.histories());
            var points = new ArrayList<>(histories.get(session.assetId()));
            points.set(points.size() - 1, new GameProgress.PricePoint(state.currentMonth(), lastPrice));
            histories.put(session.assetId(), points);
            GameProgress priced = copy(state, cash, assets, histories, state.dantaUsesMonth(), null);
            var performance = new ArrayList<>(state.performanceHistory());
            if (!performance.isEmpty() && performance.getLast().month() == state.currentMonth()) {
                performance.set(performance.size() - 1,
                        GameProgress.MonthlyPerformance.from(state.currentMonth(), Portfolio.evaluate(priced)));
            }
            return new GameProgress(priced.schemaVersion(), priced.currentMonth(), priced.totalMonths(), priced.initialCash(),
                    priced.cash(), priced.status(), priced.assets(), priced.positions(), priced.histories(), priced.trades(),
                    performance, priced.marketEvent(), priced.eventHistory(),
                    priced.pendingAugments(), priced.activeAugments(), priced.newsTriggerCount(), priced.eventChain(), priced.dantaUsesMonth(), null,
                    MonthlySettlement.recordDanta(priced.settlementBook(), new MonthlySettlement.DantaResult(
                            session.assetId(), assets.stream().filter(asset -> asset.id().equals(session.assetId())).findFirst().orElseThrow().name(),
                            session.initialCash(), proceeds, Math.subtractExact(proceeds, session.initialCash()))), priced.quests());
        } catch (ArithmeticException e) {
            throw new TradeException(TradeException.Reason.INVALID_TRADE_AMOUNT, "단타 정산 금액이 너무 큽니다.");
        }
    }

    public static GameProgress cancel(GameProgress state) {
        if (state.dantaSession() == null) return state;
        var session = requireSession(state);
        return copy(state, Math.addExact(state.cash(), session.initialCash()), state.assets(), state.histories(),
                Math.max(0, state.dantaUsesMonth() - 1), null);
    }

    private static GameProgress.DantaSession requireSession(GameProgress state) {
        if (state.dantaSession() == null) throw new TradeException(TradeException.Reason.INVALID_TRADE, "진행 중인 단타가 없습니다.");
        return state.dantaSession();
    }

    private static GameProgress copy(GameProgress s, long cash, java.util.List<GameProgress.Asset> assets,
            java.util.Map<String, java.util.List<GameProgress.PricePoint>> histories, int uses, GameProgress.DantaSession session) {
        return new GameProgress(s.schemaVersion(), s.currentMonth(), s.totalMonths(), s.initialCash(), cash,
                s.status(), assets, s.positions(), histories, s.trades(), s.performanceHistory(), s.marketEvent(),
                s.eventHistory(), s.pendingAugments(), s.activeAugments(), s.newsTriggerCount(), s.eventChain(), uses, session, s.settlementBook(), s.quests());
    }
}
