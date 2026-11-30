package com.sw.investmentgame.game.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import com.sw.investmentgame.game.domain.MonthlySettlement;
import com.sw.investmentgame.game.domain.DantaTrading;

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
import com.sw.investmentgame.common.security.CurrentUser;
import com.sw.investmentgame.auth.application.UserService;
import java.util.Objects;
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

    private final QuestService quests;
    private final CurrentUser currentUser;
    private final UserService userService;

    public GameService(GameFactory gameFactory, GamePersistence persistence, MarketEngine marketEngine,
            List<QuestCompletionSource> questCompletionSources, CurrentUser currentUser, UserService userService, QuestService quests) {
        this.quests = quests;
        this.currentUser = currentUser;
        this.userService = userService;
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
        GameEntity entity = new GameEntity(game.getId(), currentUser.getUserId(), game.getSeed(), quests.evaluate(progress));
        persistence.insert(entity);
        return entity;
    }

    @Transactional(readOnly = true)
    public GameEntity find(UUID id) {
        GameEntity entity = persistence.find(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(quests.evaluate(entity.getProgress()));
        return entity;
    }

    @Transactional
    public GameEntity trade(UUID id, String assetId, String side, int quantity) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        requireSettlementConfirmed(entity.getProgress());
        entity.updateProgress(GameTrading.execute(entity.getProgress(), assetId, side, quantity));
        return entity;
    }

    @Transactional
    public GameEntity startDanta(UUID id, String assetId, long budget, int quantity) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        requireSettlementConfirmed(entity.getProgress());
        entity.updateProgress(DantaTrading.start(entity.getProgress(), assetId, budget, quantity));
        return entity;
    }

    @Transactional
    public GameEntity tradeDanta(UUID id, String side, long price) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(DantaTrading.trade(entity.getProgress(), side, price));
        return entity;
    }

    @Transactional
    public GameEntity finishDanta(UUID id, long lastPrice) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(DantaTrading.finish(entity.getProgress(), lastPrice));
        return entity;
    }

    @Transactional
    public GameEntity cancelDanta(UUID id) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        entity.updateProgress(DantaTrading.cancel(entity.getProgress()));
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
        GameProgress progress = MonthlySettlement.ensure(GameTurn.prepareChoices(entity.getProgress(), entity.getSeed()));
        GameMonthly.checkCanAdvance(progress, currentMonth);
        requireSettlementConfirmed(progress);
        if (selectedAugmentId == null && progress.pendingAugments().isEmpty()) {
            progress = quests.evaluate(progress);
            for (var source : questCompletionSources) {
                var chain = progress.eventChain().withCompletedQuests(source.completedQuestIds(id, progress));
                progress = progress.withTurnState(progress.cash(), progress.pendingAugments(), progress.activeAugments(), chain);
            }
        }
        // Compatibility for earlier clients; selection is now a distinct, same-month action.
        GameProgress advanced = selectedAugmentId == null
                ? GameTurn.advance(progress, entity.getSeed(), currentMonth, marketEngine::calculate)
                : GameTurn.selectAugment(progress, currentMonth, selectedAugmentId);

        entity.updateProgress(quests.evaluate(selectedAugmentId == null ? MonthlySettlement.closeMonth(advanced) : advanced));
        return entity;
    }

    @Transactional
    public GameEntity selectAugment(UUID id, int currentMonth, String selectedAugmentId) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        requireSettlementConfirmed(entity.getProgress());
        entity.updateProgress(GameTurn.selectAugment(GameTurn.prepareChoices(entity.getProgress(), entity.getSeed()), currentMonth, selectedAugmentId));
        return entity;
    }

    @Transactional
    public GameResult submitResult(UUID id, String nickname) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        GameProgress state = entity.getProgress();
        requireSettlementConfirmed(entity.getProgress());
        if (state.status() != GameStatus.FINISHED || state.currentMonth() != GameProgress.TOTAL_MONTHS) {
            throw new GameException(GameException.Reason.GAME_NOT_FINISHED, "12월에 종료된 게임만 결과를 제출할 수 있습니다.");
        }
        Portfolio portfolio = Portfolio.evaluate(state);
        if (portfolio.totalAssets().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0
                || portfolio.returnRate().abs().compareTo(new BigDecimal("99999.99")) > 0) {
            throw new GameException(GameException.Reason.RESULT_OUT_OF_RANGE, "최종 점수가 리더보드 저장 범위를 초과했습니다.");
        }
        String playerName = entity.getUserId() == null ? nickname : userService.findById(entity.getUserId()).getPlayerName();
        var result = new GameResult(id, playerName, portfolio.totalAssets().intValueExact(), portfolio.returnRate());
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

    @Transactional
    public GameEntity acknowledgeSettlement(UUID id, String reportId) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        try {
            entity.updateProgress(MonthlySettlement.acknowledge(entity.getProgress(), reportId));
        } catch (IllegalArgumentException exception) {
            throw new GameException(GameException.Reason.SETTLEMENT_NOT_FOUND, exception.getMessage());
        }
        return entity;
    }

    private void requireSettlementConfirmed(GameProgress progress) {
        if (MonthlySettlement.pending(progress) != null) {
            throw new GameException(GameException.Reason.SETTLEMENT_PENDING, "월간 정산을 먼저 확인해 주세요.");
        }
    }

    private void validateState(GameEntity entity) {
        if (!Objects.equals(entity.getUserId(), currentUser.getUserId())) {
            throw new GameException(GameException.Reason.GAME_ACCESS_DENIED, "이 게임을 시작한 계정으로 접속해 주세요.");
        }
        GameProgress progress = entity.getProgress();
        if (progress == null || progress.schemaVersion() != GameProgress.SCHEMA_VERSION) {
            throw new GameException(GameException.Reason.GAME_STATE_INVALID,
                    "지원하지 않는 게임 저장 형식입니다.");
        }
    }
}
