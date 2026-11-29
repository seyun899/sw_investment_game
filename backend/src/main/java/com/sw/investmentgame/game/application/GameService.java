package com.sw.investmentgame.game.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.sw.investmentgame.game.domain.Game;
import com.sw.investmentgame.game.domain.GameFactory;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameMonthly;
import com.sw.investmentgame.game.domain.GameResult;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.GameTrading;
import com.sw.investmentgame.game.domain.GameTurn;
import com.sw.investmentgame.game.domain.LeaderboardEntry;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.persistence.GameEntity;
import com.sw.investmentgame.game.persistence.GamePersistence;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class GameService {

    private final GameFactory gameFactory;
    private final GamePersistence persistence;
    private final MarketEngine marketEngine;
    private final List<QuestCompletionSource> questCompletionSources;

    public GameService(GameFactory gameFactory, GamePersistence persistence, MarketEngine marketEngine) {
        this(gameFactory, persistence, marketEngine, List.of());
    }

    @Autowired
    public GameService(GameFactory gameFactory, GamePersistence persistence, MarketEngine marketEngine,
            List<QuestCompletionSource> questCompletionSources) {
        this.gameFactory = gameFactory;
        this.persistence = persistence;
        this.marketEngine = marketEngine;
        this.questCompletionSources = List.copyOf(questCompletionSources);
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
        return advanceMonth(id, currentMonth, null);
    }

    @Transactional
    public GameEntity advanceMonth(UUID id, int currentMonth, String selectedAugmentId) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        GameProgress progress = GameTurn.prepareChoices(entity.getProgress(), entity.getSeed());
        GameMonthly.checkCanAdvance(progress, currentMonth);
        if (selectedAugmentId == null && progress.pendingAugments().isEmpty()) {
            for (var source : questCompletionSources) {
                var chain = progress.eventChain().withCompletedQuests(source.completedQuestIds(id, progress));
                progress = progress.withTurnState(progress.cash(), progress.pendingAugments(), progress.activeAugments(), chain);
            }
        }
        // Compatibility for earlier clients; selection is now a distinct, same-month action.
        GameProgress advanced = selectedAugmentId == null
                ? GameTurn.advance(progress, entity.getSeed(), currentMonth, marketEngine::calculate)
                : GameTurn.selectAugment(progress, currentMonth, selectedAugmentId);

        entity.updateProgress(advanced);
        return entity;
    }

    @Transactional
    public GameEntity selectAugment(UUID id, int currentMonth, String selectedAugmentId) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(GameTurn.selectAugment(GameTurn.prepareChoices(entity.getProgress(), entity.getSeed()), currentMonth, selectedAugmentId));
        return entity;
    }

    @Transactional
    public GameResult submitResult(UUID id, String nickname) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        GameProgress state = entity.getProgress();
        if (state.status() != GameStatus.FINISHED || state.currentMonth() != GameProgress.TOTAL_MONTHS) {
            throw new GameException(GameException.Reason.GAME_NOT_FINISHED, "12월에 종료된 게임만 결과를 제출할 수 있습니다.");
        }
        Portfolio portfolio = Portfolio.evaluate(state);
        if (portfolio.totalAssets().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0
                || portfolio.returnRate().abs().compareTo(new BigDecimal("99999.99")) > 0) {
            throw new GameException(GameException.Reason.RESULT_OUT_OF_RANGE, "최종 점수가 리더보드 저장 범위를 초과했습니다.");
        }
        var result = new GameResult(id, nickname, portfolio.totalAssets().intValueExact(), portfolio.returnRate());
        try {
            persistence.insertResult(result);
        } catch (DuplicateKeyException exception) {
            throw new GameException(GameException.Reason.RESULT_ALREADY_SUBMITTED, "이미 결과를 제출한 게임입니다.");
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard() {
        return persistence.findLeaderboard();
    }

    private void validateState(GameEntity entity) {
        GameProgress progress = entity.getProgress();
        if (progress == null || progress.schemaVersion() != GameProgress.SCHEMA_VERSION) {
            throw new GameException(GameException.Reason.GAME_STATE_INVALID,
                    "지원하지 않는 게임 저장 형식입니다.");
        }
    }
}
