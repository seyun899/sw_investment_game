package com.sw.investmentgame.game.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.persistence.GameEntity;

public record GameResponse(
        UUID gameId,
        int currentMonth,
        int totalMonths,
        long initialCash,
        long cash,
        GameStatus status,
        List<GameProgress.Asset> assets,
        Map<String, GameProgress.Position> positions,
        Map<String, List<GameProgress.PricePoint>> histories,
        List<GameProgress.Trade> trades) {

    public static GameResponse from(GameEntity entity) {
        GameProgress state = entity.getProgress();
        return new GameResponse(entity.getId(), state.currentMonth(), state.totalMonths(),
                state.initialCash(), state.cash(), state.status(), state.assets(), state.positions(),
                state.histories(), state.trades());
    }
}
