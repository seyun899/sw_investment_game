package com.sw.investmentgame.game.application;

import java.util.UUID;

import com.sw.investmentgame.game.domain.Game;
import com.sw.investmentgame.game.domain.GameFactory;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameTrading;
import com.sw.investmentgame.game.domain.GameMonthly;
import com.sw.investmentgame.game.persistence.GameEntity;
import com.sw.investmentgame.game.persistence.GamePersistence;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class GameService {

    private final GameFactory gameFactory;
    private final GamePersistence persistence;
    private final MarketEngine marketEngine;

    public GameService(GameFactory gameFactory, GamePersistence persistence, MarketEngine marketEngine) {
        this.gameFactory = gameFactory;
        this.persistence = persistence;
        this.marketEngine = marketEngine;
    }

    @Transactional
    public GameEntity create() {
        Game game = gameFactory.create();
        GameProgress progress;
        try {
            progress = GameProgress.start(game, persistence.findAssetCatalog());
        } catch (IllegalArgumentException exception) {
            throw new GameException(GameException.Reason.ASSET_CATALOG_UNAVAILABLE,
                    "종목 기본 데이터가 준비되지 않았습니다.");
        }
        GameEntity entity = new GameEntity(game.getId(), game.getSeed(), progress);
        persistence.insert(entity);
        return entity;
    }

    @Transactional(readOnly = true)
    public GameEntity find(UUID id) {
        GameEntity entity = persistence.find(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        return entity;
    }

    @Transactional
    public GameEntity trade(UUID id, String assetId, String side, int quantity) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(GameTrading.execute(entity.getProgress(), assetId, side, quantity));
        return entity;
    }

    @Transactional
    public GameEntity advanceMonth(UUID id, int currentMonth) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        GameMonthly.checkCanAdvance(entity.getProgress(), currentMonth);
        var prices = marketEngine.calculate(entity.getSeed(), currentMonth + 1, entity.getProgress().assets());
        entity.updateProgress(GameMonthly.advance(entity.getProgress(), currentMonth, prices));
        return entity;
    }

    private void validateState(GameEntity entity) {
        GameProgress progress = entity.getProgress();
        if (progress == null || progress.schemaVersion() != GameProgress.SCHEMA_VERSION) {
            throw new GameException(GameException.Reason.GAME_STATE_INVALID,
                    "지원하지 않는 게임 저장 형식입니다.");
        }
    }
}
