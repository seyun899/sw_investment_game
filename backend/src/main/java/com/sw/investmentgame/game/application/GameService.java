package com.sw.investmentgame.game.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sw.investmentgame.game.domain.ActiveAugment;
import com.sw.investmentgame.game.domain.AugmentOption;
import com.sw.investmentgame.game.domain.Game;
import com.sw.investmentgame.game.domain.GameFactory;
import com.sw.investmentgame.game.domain.GameMonthly;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameResult;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.GameTrading;
import com.sw.investmentgame.game.domain.LeaderboardEntry;
import com.sw.investmentgame.game.domain.MarketEventCatalog;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.domain.SpecialEventCatalog;
import com.sw.investmentgame.game.persistence.GameEntity;
import com.sw.investmentgame.game.persistence.GamePersistence;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("db")
public class GameService {

    private static final BigDecimal BONUS_RATE_0_5_PCT = new BigDecimal("0.005");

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
        return advanceMonth(id, currentMonth, null);
    }

    @Transactional
    public GameEntity advanceMonth(UUID id, int currentMonth, String selectedAugmentId) {
        GameEntity entity = persistence.findForUpdate(id).orElseThrow(() ->
                new GameException(GameException.Reason.GAME_NOT_FOUND, "게임을 찾을 수 없습니다."));
        validateState(entity);
        GameProgress progress = entity.getProgress();
        GameMonthly.checkCanAdvance(progress, currentMonth);

        int nextMonth = currentMonth + 1;

        if (progress.pendingAugments().isEmpty()) {
            List<AugmentOption> choices = SpecialEventCatalog.rollThreeAugments(entity.getSeed(), nextMonth);
            GameProgress waitingState = new GameProgress(
                    progress.schemaVersion(), progress.currentMonth(), progress.totalMonths(),
                    progress.initialCash(), progress.cash(), progress.status(),
                    progress.assets(), progress.positions(), progress.histories(), progress.trades(),
                    progress.performanceHistory(), progress.marketEvent(), progress.eventHistory(),
                    choices, progress.activeAugments(), progress.newsTriggerCount());
            entity.updateProgress(waitingState);
            return entity;
        }

        List<ActiveAugment> updatedActive = new ArrayList<>(
                progress.activeAugments().stream()
                        .map(ActiveAugment::decrementMonth)
                        .filter(aug -> !aug.isExpired())
                        .toList());
        long updatedCash = progress.cash();

        if (selectedAugmentId == null || selectedAugmentId.isBlank()) {
            throw new IllegalArgumentException("선택한 증강 ID를 지정해 주세요.");
        }
        AugmentOption chosen = progress.pendingAugments().stream()
                .filter(opt -> opt.id().equals(selectedAugmentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 증강 선택입니다."));
        if (chosen.effectType() == AugmentOption.EffectType.CASH_BONUS) {
            updatedCash = Math.addExact(updatedCash, chosen.value().longValueExact());
        } else if (chosen.durationMonths() > 0) {
            updatedActive.add(chosen.toActive());
        }

        var basePrices = marketEngine.calculate(entity.getSeed(), nextMonth, progress.assets());
        var event = MarketEventCatalog.pickEvent(entity.getSeed(), nextMonth, progress.eventHistory());
        var marketPrices = MarketEventCatalog.applyEffects(progress.assets(), basePrices, event);

        var surprise = SpecialEventCatalog.rollSurpriseEvent(entity.getSeed(), nextMonth);
        if (surprise != null && surprise.mode() == SpecialEventCatalog.SurpriseMode.STANDALONE && surprise.cashDelta() != 0L) {
            updatedCash = Math.max(0L, Math.addExact(updatedCash, surprise.cashDelta()));
        }

        // 1. 관망 보너스: 해당 월에 매수/매도 거래가 없으면 잔여 현금의 0.5% 지급
        updatedCash = applyWatchBonus(progress, currentMonth, updatedCash);

        var finalPrices = SpecialEventCatalog.applyAugmentsAndSurprise(
                progress.assets(), marketPrices, updatedActive, surprise);

        // 2. 첫 매수 보너스(+0.5%p) & 3개월 이상 연속 보유 보너스(+0.5%p) 반영
        Map<String, Long> bonusedPrices = applyHoldingAndFirstBuyBonuses(progress, currentMonth, finalPrices);

        List<ActiveAugment> nextActive = List.copyOf(updatedActive);

        int nextTriggerCount = progress.newsTriggerCount() + (SpecialEventCatalog.isNewsTrigger(event) ? 1 : 0);
        boolean triggerSpecial = nextTriggerCount >= SpecialEventCatalog.NEWS_TRIGGER_THRESHOLD;
        int finalTriggerCount = triggerSpecial ? 0 : nextTriggerCount;

        GameProgress cashApplied = new GameProgress(
                progress.schemaVersion(), progress.currentMonth(), progress.totalMonths(),
                progress.initialCash(), updatedCash, progress.status(),
                progress.assets(), progress.positions(), progress.histories(), progress.trades(),
                progress.performanceHistory(), progress.marketEvent(), progress.eventHistory(),
                List.of(), nextActive, finalTriggerCount);

        GameProgress advanced = GameMonthly.advance(cashApplied, currentMonth, bonusedPrices, event);

        if (triggerSpecial) {
            var special = SpecialEventCatalog.disasterSpecialEvent();
            int skippedMonth = Math.min(GameProgress.TOTAL_MONTHS, advanced.currentMonth() + special.extraMonthsSkipped());
            GameStatus nextStatus = skippedMonth >= GameProgress.TOTAL_MONTHS ? GameStatus.FINISHED : advanced.status();
            advanced = new GameProgress(
                    advanced.schemaVersion(), skippedMonth, advanced.totalMonths(),
                    advanced.initialCash(), advanced.cash(), nextStatus,
                    advanced.assets(), advanced.positions(), advanced.histories(), advanced.trades(),
                    advanced.performanceHistory(), advanced.marketEvent(), advanced.eventHistory(),
                    List.of(), advanced.activeAugments(), advanced.newsTriggerCount());
        }

        entity.updateProgress(advanced);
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

    private long applyWatchBonus(GameProgress progress, int currentMonth, long cash) {
        if (cash <= 0L || progress.trades() == null) {
            return cash;
        }
        boolean tradedThisMonth = progress.trades().stream()
                .anyMatch(trade -> trade.month() == currentMonth);
        if (tradedThisMonth) {
            return cash;
        }
        long bonus = BigDecimal.valueOf(cash)
                .multiply(BONUS_RATE_0_5_PCT)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
        return Math.addExact(cash, bonus);
    }

    private Map<String, Long> applyHoldingAndFirstBuyBonuses(
            GameProgress progress,
            int currentMonth,
            Map<String, Long> basePrices) {
        if (basePrices == null || basePrices.isEmpty() || progress.positions() == null || progress.positions().isEmpty()) {
            return basePrices;
        }

        List<GameProgress.Trade> trades = progress.trades() == null ? List.of() : progress.trades();
        Map<String, Long> adjusted = new HashMap<>(basePrices);

        for (GameProgress.Asset asset : progress.assets()) {
            String assetId = asset.id();
            GameProgress.Position position = progress.positions().get(assetId);
            if (position == null || position.quantity() <= 0) {
                continue;
            }
            Long currentPrice = adjusted.get(assetId);
            if (currentPrice == null || currentPrice <= 0L) {
                continue;
            }

            BigDecimal bonusRateSum = BigDecimal.ZERO;

            // 해당 달 첫 매수 종목 보너스 (+0.5%p)
            var firstBuyMonth = trades.stream()
                    .filter(t -> assetId.equals(t.assetId()))
                    .filter(t -> "BUY".equalsIgnoreCase(t.side()))
                    .mapToInt(GameProgress.Trade::month)
                    .min();
            if (firstBuyMonth.isPresent() && firstBuyMonth.getAsInt() == currentMonth) {
                bonusRateSum = bonusRateSum.add(BONUS_RATE_0_5_PCT);
            }

            // 3개월 이상 연속 보유 종목 보너스 (+0.5%p)
            if (currentMonth >= 3) {
                int windowStart = currentMonth - 2;
                boolean soldInWindow = trades.stream()
                        .filter(t -> assetId.equals(t.assetId()))
                        .filter(t -> "SELL".equalsIgnoreCase(t.side()))
                        .anyMatch(t -> t.month() >= windowStart && t.month() <= currentMonth);
                if (!soldInWindow) {
                    bonusRateSum = bonusRateSum.add(BONUS_RATE_0_5_PCT);
                }
            }

            if (bonusRateSum.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal multiplier = BigDecimal.ONE.add(bonusRateSum);
                long boostedPrice = Math.max(
                        1L,
                        BigDecimal.valueOf(currentPrice)
                                .multiply(multiplier)
                                .setScale(0, RoundingMode.HALF_UP)
                                .longValue()
                );
                adjusted.put(assetId, boostedPrice);
            }
        }

        return adjusted;
    }

    private void validateState(GameEntity entity) {
        GameProgress progress = entity.getProgress();
        if (progress == null || progress.schemaVersion() != GameProgress.SCHEMA_VERSION) {
            throw new GameException(GameException.Reason.GAME_STATE_INVALID,
                    "지원하지 않는 게임 상태 형식입니다.");
        }
    }
}