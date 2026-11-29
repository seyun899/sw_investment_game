package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static com.sw.investmentgame.game.domain.MonthException.Reason.*;

public final class GameMonthly {
    private GameMonthly() {
    }

    public static void checkCanAdvance(GameProgress state, int expectedMonth) {
        if (expectedMonth < 1 || expectedMonth > 12) {
            throw new MonthException(INVALID_MONTH, "현재 월은 1~12 사이의 정수여야 합니다.");
        }
        if (state.currentMonth() < 1 || state.currentMonth() > 12 || state.totalMonths() != 12 || state.status() == null) {
            throw new MonthException(INVALID_GAME_STATE, "저장된 게임 월 정보가 올바르지 않습니다.");
        }
        if (state.status() == GameStatus.FINISHED || state.currentMonth() == 12) {
            throw new MonthException(GAME_FINISHED, "12월 이후에는 진행할 수 없습니다.");
        }
        if (state.currentMonth() != expectedMonth) {
            throw new MonthException(MONTH_MISMATCH, "이미 월이 변경되었습니다. 게임을 다시 조회해 주세요.");
        }
        if (state.dantaSession() != null) {
            throw new MonthException(GAME_FINISHED, "단타가 끝난 뒤 다음 달로 진행할 수 있습니다.");
        }
    }

    public static GameProgress advance(GameProgress state, int expectedMonth, Map<String, Long> prices) {
        return advance(state, expectedMonth, prices, null);
    }

    public static GameProgress advance(
            GameProgress state,
            int expectedMonth,
            Map<String, Long> prices,
            MarketEventCatalog.EventDefinition eventDefinition) {
        checkCanAdvance(state, expectedMonth);
        var ids = state.assets().stream().map(GameProgress.Asset::id).collect(Collectors.toSet());
        if (ids.isEmpty() || ids.size() != state.assets().size()
                || prices == null || !prices.keySet().equals(ids)
                || prices.values().stream().anyMatch(price -> price == null || price <= 0)) {
            throw new MonthException(INVALID_MARKET_RESPONSE, "가격 계산 응답이 올바르지 않습니다.");
        }
        int month = state.currentMonth() + 1;
        var histories = new HashMap<>(state.histories());
        var assets = state.assets().stream().map(asset -> {
            var oldHistory = state.histories().get(asset.id());
            if (asset.price() <= 0 || oldHistory == null || oldHistory.size() != state.currentMonth()
                    || oldHistory.getLast().month() != state.currentMonth()) {
                throw new MonthException(INVALID_GAME_STATE, "가격 또는 월별 이력이 올바르지 않습니다.");
            }
            long price = prices.get(asset.id());
            BigDecimal changeRate = BigDecimal.valueOf(price).subtract(BigDecimal.valueOf(asset.price()))
                    .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(asset.price()), MathContext.DECIMAL128);
            var history = new ArrayList<>(oldHistory);
            history.add(new GameProgress.PricePoint(month, price));
            histories.put(asset.id(), history);
            return new GameProgress.Asset(asset.id(), asset.symbol(), asset.name(), asset.category(), price,
                    changeRate, asset.minChangeRate(), asset.maxChangeRate());
        }).toList();

        GameProgress.MarketEvent nextMarketEvent = eventDefinition != null
                ? GameProgress.MarketEvent.from(month, eventDefinition)
                : state.marketEvent();
        var nextEventHistory = new ArrayList<>(state.eventHistory());
        if (eventDefinition != null) {
            nextEventHistory.add(GameProgress.OccurredEvent.from(month, eventDefinition));
        }

        GameProgress nextState = new GameProgress(state.schemaVersion(), month, state.totalMonths(), state.initialCash(), state.cash(),
                month == 12 ? GameStatus.FINISHED : GameStatus.PLAYING, assets, state.positions(), histories, state.trades(),
                state.performanceHistory(), nextMarketEvent, nextEventHistory,
                0, null, state.pendingAugments(), state.activeAugments(), state.newsTriggerCount(), state.settlementBook());
        var performanceHistory = new ArrayList<>(state.performanceHistory());
        performanceHistory.add(GameProgress.MonthlyPerformance.from(month, Portfolio.evaluate(nextState)));

        return new GameProgress(state.schemaVersion(), month, state.totalMonths(), state.initialCash(), state.cash(),
                month == 12 ? GameStatus.FINISHED : GameStatus.PLAYING, assets, state.positions(), histories, state.trades(),
                performanceHistory, nextMarketEvent, nextEventHistory,
                0, null, state.pendingAugments(), state.activeAugments(), state.newsTriggerCount(), state.settlementBook());
    }
}
