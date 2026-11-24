package com.sw.investmentgame.game.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.domain.QuestProgress;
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

        // quests전달 필드 추가
        List<QuestResponse> quests
) {

    public static GameResponse from(GameEntity entity) {
        GameProgress state = entity.getProgress();
        Map<String, Position> positions = state.positions().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                        entry -> new Position(entry.getValue().quantity(), entry.getValue().averagePrice())));
        return new GameResponse(entity.getId(), state.currentMonth(), state.totalMonths(),
                state.initialCash(), state.cash(), state.status(), state.assets().stream()
                        .map(asset -> new Asset(asset.id(), asset.symbol(), asset.name(), asset.category(), asset.price(), asset.changeRate())).toList(), positions,
                state.histories(), state.trades(), Portfolio.evaluate(state), state.performanceHistory(),
                state.marketEvent(), state.eventHistory(),
                
                // quests필드의 데이터를 QuestResponse의 필드 형태로 포맷해서 전달
                state.quests().stream()
                        .map(QuestResponse::from)
                        .toList()
        );
    }

    public record Position(int quantity, BigDecimal averagePrice) {
    }

    public record Asset(String id, String symbol, String name, String category, long price, BigDecimal changeRate) {
    }

    public record QuestResponse(
            int questId,
            String name,
            String description,
            boolean completed
    ) {
        public static QuestResponse from(QuestProgress quest) {
            return new QuestResponse(
                    quest.questId(),
                    quest.name(),
                    quest.description(),
                    quest.completed()
            );
        }
    }
}