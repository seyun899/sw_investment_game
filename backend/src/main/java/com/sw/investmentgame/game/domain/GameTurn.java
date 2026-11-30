package com.sw.investmentgame.game.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Pure turn orchestration; GameService owns the transaction and row lock. */
public final class GameTurn {
    @FunctionalInterface
    public interface PriceCalculator {
        Map<String, Long> calculate(long seed, int month, List<GameProgress.Asset> assets);
    }

    private GameTurn() {}

    /** Deterministic compatibility for saved, unselected choices from the former separate augment pool. */
    public static GameProgress prepareChoices(GameProgress state, long seed) {
        if (state.status() == GameStatus.PLAYING && state.currentMonth() > 1
                && !state.pendingAugments().isEmpty()
                && state.pendingAugments().stream().anyMatch(option -> option.normalEvent() == null)) {
            return state.withTurnState(state.cash(), MarketEventCatalog.choices(seed, state.currentMonth(), state.eventHistory(), state.eventChain().completedQuestIds()),
                    state.activeAugments(), state.eventChain());
        }
        return state;
    }

    public static GameProgress selectAugment(GameProgress state, int expectedMonth, String selectedId) {
        GameMonthly.checkCanAdvance(state, expectedMonth);
        var chosen = state.pendingAugments().stream().filter(option -> option.id().equals(selectedId))
                .findFirst().orElseThrow(() -> new MonthException(MonthException.Reason.INVALID_AUGMENT,
                        "이번 달에 제공된 일반 이벤트를 선택해 주세요."));
        long cash = state.cash();
        var active = new ArrayList<>(state.activeAugments());
        if (chosen.effectType() == AugmentOption.EffectType.CASH_BONUS) {
            cash = Math.addExact(cash, chosen.value().longValueExact());
        } else if (chosen.durationMonths() == 0 && chosen.normalEvent() != null) {
            cash = Math.addExact(cash, chosen.normalEvent().cashDelta());
        } else if (chosen.durationMonths() > 0) {
            active.add(chosen.toActive());
        }
        // Selection changes neither month nor news; retries cannot award a bonus twice.
        var selected = state.withTurnState(cash, List.of(), active, state.eventChain());
        selected = MonthlySettlement.recordCash(MonthlySettlement.ensure(selected), chosen.title(), cash - state.cash());
        return chosen.normalEvent() == null ? selected : selected.withSelectedNormalEvent(chosen.normalEvent());
    }

    public static GameProgress advance(GameProgress state, long seed, int expectedMonth, PriceCalculator engine) {
        GameMonthly.checkCanAdvance(state, expectedMonth);
        if (!state.pendingAugments().isEmpty()) {
            throw new MonthException(MonthException.Reason.AUGMENT_REQUIRED, "이번 달 일반 이벤트를 먼저 선택해 주세요.");
        }
        state = MonthlySettlement.ensure(state);
        int targetMonth = expectedMonth + 1;
        var basePrices = engine.calculate(seed, targetMonth, state.assets());
        var prices = basePrices;
        var surprise = TurnEventCatalog.rollSurpriseEvent(seed, expectedMonth);
        long cash = state.cash();
        var surprises = new ArrayList<>(state.eventChain().surpriseHistory());
        for (var augment : state.activeAugments()) {
            if (augment.remainingMonths() > 0 && augment.effectType() == AugmentOption.EffectType.NORMAL_EVENT
                    && augment.normalEvent() != null) {
                cash = Math.max(0L, Math.addExact(cash, augment.normalEvent().cashDelta()));
            }
        }
        if (surprise != null) {
            long before = cash;
            cash = Math.max(0L, Math.addExact(cash, surprise.cashDelta()));
            surprises.add(new EventChainProgress.SurpriseOccurrence(surprise.id(), expectedMonth,
                    surprise.title(), surprise.description(), surprise.targetCategory(), surprise.rateDelta(), cash - before));
        }
        long watchBonus = TradingBonuses.watchBonus(state, cash);
        cash = Math.addExact(cash, watchBonus);
        prices = TurnEventCatalog.applyAugmentsAndSurprise(state.assets(), prices, state.activeAugments(), surprise);
        prices = TradingBonuses.adjustPrices(state, prices);
        var active = ageAugments(state.activeAugments());
        var discovered = NewsCatalog.discover(seed, expectedMonth, state.eventChain().discoveredNews());
        var specialHistory = new ArrayList<>(state.eventChain().specialEventHistory());
        int skipped = 0;
        var ready = new ArrayList<>(SpecialEventCatalog.ready(discovered, specialHistory, state.eventChain().completedQuestIds()));
        for (var event : ready) {
            var beforePrices = prices;
            prices = SpecialEventCatalog.applyEffects(state.assets(), prices, event);
            var changes = new ArrayList<EventChainProgress.PriceChange>();
            for (var asset : state.assets()) {
                long before = beforePrices.get(asset.id()), after = prices.get(asset.id());
                if (before != after) changes.add(new EventChainProgress.PriceChange(asset.id(), before, after));
            }
            long beforeCash = cash;
            cash = Math.max(0L, Math.addExact(cash, event.cashDelta()));
            int eventSkip = Math.min(Math.max(0, 1 - skipped),
                    Math.min(event.extraMonthsSkipped(), GameProgress.TOTAL_MONTHS - targetMonth));
            skipped += eventSkip;
            specialHistory.add(new EventChainProgress.SpecialOccurrence(event.id(), expectedMonth,
                    event.requiredNewsIds(), event.effects(), cash - beforeCash, eventSkip, changes));
        }
        var chain = new EventChainProgress(discovered, specialHistory, surprises,
                new EventChainProgress.Transition(expectedMonth, targetMonth + skipped, skipped), state.eventChain().completedQuestIds());
        var cashApplied = state.withTurnState(cash, List.of(), active, chain);
        cashApplied = MonthlySettlement.recordCash(cashApplied, "월간 이벤트", cash - state.cash() - watchBonus);
        cashApplied = MonthlySettlement.recordCash(cashApplied, "관망 보너스", watchBonus);
        var advanced = GameMonthly.advance(cashApplied, expectedMonth, prices);
        if (skipped > 0) {
            // Generate real snapshots, without rolling news, surprise, market event or augment choices.
            var skipPrices = engine.calculate(seed, advanced.currentMonth() + 1, advanced.assets());
            skipPrices = TurnEventCatalog.applyAugmentsAndSurprise(advanced.assets(), skipPrices, advanced.activeAugments(), null);
            advanced = GameMonthly.advance(advanced, advanced.currentMonth(), skipPrices);
            advanced = advanced.withTurnState(advanced.cash(), List.of(), ageAugments(advanced.activeAugments()), chain);
        }
        var choices = advanced.status() == GameStatus.PLAYING
                ? MarketEventCatalog.choices(seed, advanced.currentMonth(), advanced.eventHistory(), advanced.eventChain().completedQuestIds()) : List.<AugmentOption>of();
        return advanced.withTurnState(advanced.cash(), choices, advanced.activeAugments(), chain);
    }

    private static List<ActiveAugment> ageAugments(List<ActiveAugment> active) {
        return active.stream().map(ActiveAugment::decrementMonth).filter(augment -> !augment.isExpired()).toList();
    }
}
