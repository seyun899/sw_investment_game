package com.sw.investmentgame.game.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.sw.investmentgame.game.domain.ActiveAugment;
import com.sw.investmentgame.game.domain.AugmentOption;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.domain.MonthlySettlement;
import com.sw.investmentgame.game.persistence.GameEntity;

public record GameResponse(
        UUID gameId,
        int currentMonth,
        int totalMonths,
        long initialCash,
        long cash,
        GameStatus status,
        List<Asset> assets,
        Map<String, Position> positions,
        Map<String, List<GameProgress.PricePoint>> histories,
        List<GameProgress.Trade> trades,
        Portfolio portfolio,
        List<GameProgress.MonthlyPerformance> performanceHistory,
        GameProgress.MarketEvent marketEvent,
        List<GameProgress.OccurredEvent> eventHistory,
        int dantaUsesMonth,
        GameProgress.DantaSession dantaSession,
        List<AugmentOption> pendingAugments,
        List<ActiveAugment> activeAugments,
        int newsTriggerCount,
        EventChainResponse eventChain,
        boolean canTrade, MonthlySettlement.Report pendingSettlement, List<QuestResponse> quests) {
    public record QuestResponse(int questId, String name, String description, boolean completed) {}

    public static GameResponse from(GameEntity entity) {
        GameProgress state = com.sw.investmentgame.game.domain.GameTurn.prepareChoices(entity.getProgress(), entity.getSeed());
        Map<String, Position> positions = state.positions().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                        entry -> new Position(entry.getValue().quantity(), entry.getValue().averagePrice())));
        return new GameResponse(entity.getId(), state.currentMonth(), state.totalMonths(),
                state.initialCash(), state.cash(), state.status(), state.assets().stream()
                        .map(asset -> new Asset(asset.id(), asset.symbol(), asset.name(), asset.category(), asset.price(), asset.changeRate())).toList(), positions,
                state.histories(), state.trades(), Portfolio.evaluate(state), state.performanceHistory(),
                state.marketEvent(), state.eventHistory(), state.dantaUsesMonth(), state.dantaSession(), state.pendingAugments(), state.activeAugments(),
                state.newsTriggerCount(), EventChainResponse.from(state),
                state.status() == GameStatus.PLAYING && state.pendingAugments().isEmpty() && MonthlySettlement.pending(state) == null && state.dantaSession() == null, MonthlySettlement.pending(state),
                state.quests().stream().map(q -> new QuestResponse(q.questId(), q.name(), q.description(), q.completed())).toList());
    }

    public record Position(int quantity, BigDecimal averagePrice) {
    }

    public record Asset(String id, String symbol, String name, String category, long price, BigDecimal changeRate) {
    }
}
