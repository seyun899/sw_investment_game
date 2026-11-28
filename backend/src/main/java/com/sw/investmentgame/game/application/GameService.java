package com.sw.investmentgame.game.application;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;
import java.util.Objects;

import com.sw.investmentgame.game.domain.Game;
import com.sw.investmentgame.game.domain.GameFactory;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameResult;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.domain.GameTrading;
import com.sw.investmentgame.game.domain.GameMonthly;
import com.sw.investmentgame.game.domain.MarketEventCatalog;
import com.sw.investmentgame.game.persistence.GameEntity;
import com.sw.investmentgame.game.persistence.GamePersistence;
import com.sw.investmentgame.game.domain.LeaderboardEntry;
import com.sw.investmentgame.auth.application.UserService;
import com.sw.investmentgame.common.security.CurrentUser;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class GameService {

    private final GameFactory gameFactory;
    private final GamePersistence persistence;
    private final MarketEngine marketEngine;
    private final QuestService questService;
    private final CurrentUser currentUser;
    private final UserService userService;

    public GameService(
            GameFactory gameFactory,
            GamePersistence persistence,
            MarketEngine marketEngine,
            QuestService questService,
            CurrentUser currentUser,
            UserService userService) {

        this.gameFactory = gameFactory;
        this.persistence = persistence;
        this.marketEngine = marketEngine;
        this.questService = questService;
        this.currentUser = currentUser;
        this.userService = userService;
    }

    @Transactional
    public GameEntity create() {
        Integer userId = currentUser.getUserId();

        Game game = gameFactory.create();

        // quests 초기화
        List<QuestProgress> quests = questService.initialize();

        GameProgress progress;
        try {
            progress = GameProgress.start(game, persistence.findAssetCatalog(), quests);
        } catch (IllegalArgumentException exception) {
            throw new GameException(GameException.Reason.ASSET_CATALOG_UNAVAILABLE,
                    "종목 기본 데이터가 준비되지 않았습니다.");
        }

        // 유저 정보 전달을 위해 userId 추가
        GameEntity entity = new GameEntity(game.getId(), userId, game.getSeed(), progress);
        persistence.insert(entity);
        return entity;
    }

    @Transactional(readOnly = true)
    public GameEntity find(UUID id) {
        GameEntity entity = persistence.find(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        
        validateOwnership(entity);
        validateState(entity);
        return entity;
    }

    @Transactional
    public GameEntity trade(UUID id, String assetId, String side, int quantity) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));

        validateOwnership(entity);
        validateState(entity);
        entity.updateProgress(GameTrading.execute(entity.getProgress(), assetId, side, quantity));
        return entity;
    }

    @Transactional
    public GameEntity advanceMonth(UUID id, int currentMonth) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));

        validateOwnership(entity);
        validateState(entity);

        GameProgress progress = entity.getProgress();

        GameMonthly.checkCanAdvance(progress, currentMonth);

        int nextMonth = currentMonth + 1;
        var basePrices = marketEngine.calculate(entity.getSeed(), nextMonth, progress.assets());
        var event = MarketEventCatalog.pickEvent(entity.getSeed(), nextMonth, progress.eventHistory());
        var adjustedPrices = MarketEventCatalog.applyEffects(progress.assets(), basePrices, event);

        // quests 목표 달성 검사를 위해 월 진행과 목표 달성 검사를 분리하기 위해 월이 진행된 GameProgress데이터를 변수에 저장한 뒤 퀘스트 평가 메서드를 실행. 이후 updateProgress() 메서드를 실행함
        GameProgress nextProgress = GameMonthly.advance(
            progress, currentMonth, adjustedPrices, event
        );

        // quests 평가
        nextProgress = questService.evaluate(nextProgress);

        entity.updateProgress(nextProgress);

        return entity;
    }

    @Transactional
    public GameResult submitResult(UUID id, String nickname) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));

        validateOwnership(entity);
        validateState(entity);

        GameProgress state = entity.getProgress();
        if (state.status() != GameStatus.FINISHED || state.currentMonth() != GameProgress.TOTAL_MONTHS) {
            throw new GameException(GameException.Reason.GAME_NOT_FINISHED, "12월에 종료된 게임만 결과를 제출할 수 있습니다.");
        }
        Portfolio portfolio = Portfolio.evaluate(state);
        // The DB team's leaderboard uses signed INT won and DECIMAL(7,2) percent.
        if (portfolio.totalAssets().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0
                || portfolio.returnRate().abs().compareTo(new BigDecimal("99999.99")) > 0) {
            throw new GameException(GameException.Reason.RESULT_OUT_OF_RANGE, "최종 점수가 리더보드 저장 범위를 초과했습니다.");
        }

        String resultNickname;

        if (entity.getUserId() == null) {
            resultNickname = nickname;
        } else {
            resultNickname = userService.findById(entity.getUserId()).getPlayerName();
        }

        var result = new GameResult(
            id,
            resultNickname,
            portfolio.totalAssets().intValueExact(),
            portfolio.returnRate()
        );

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

    private void validateOwnership(GameEntity entity) {
        Integer currentUserId = currentUser.getUserId();

        if (!Objects.equals(entity.getUserId(), currentUserId)) {
            throw new GameException(
                    GameException.Reason.GAME_ACCESS_DENIED,
                    "게임에 접근할 권한이 없습니다."
            );
        }
    }
}