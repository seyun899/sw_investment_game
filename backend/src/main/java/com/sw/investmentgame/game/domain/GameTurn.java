package com.sw.investmentgame.game.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure turn orchestration; GameService owns the transaction and row lock. */
public final class GameTurn {
    @FunctionalInterface
    public interface PriceCalculator {
        Map<String, Long> calculate(long seed, int month, List<GameProgress.Asset> assets);
    }

    private GameTurn() {}

    public static GameProgress selectAugment(GameProgress state, int expectedMonth, String selectedId) {
        GameMonthly.checkCanAdvance(state, expectedMonth);
        var chosen = state.pendingAugments().stream().filter(option -> option.id().equals(selectedId))
                .findFirst().orElseThrow(() -> new MonthException(MonthException.Reason.INVALID_AUGMENT,
                        "이번 달에 제공된 증강을 선택해 주세요."));
        long cash = state.cash();
        var active = new ArrayList<>(state.activeAugments());
        if (chosen.effectType() == AugmentOption.EffectType.CASH_BONUS) {
            cash = Math.addExact(cash, chosen.value().longValueExact());
        } else if (chosen.durationMonths() > 0) {
            active.add(chosen.toActive());
        }
        // Selection changes neither month nor news; retries cannot award a bonus twice.
        return state.withTurnState(cash, List.of(), active, state.eventChain());
    }

    public static GameProgress advance(GameProgress state, long seed, int expectedMonth, PriceCalculator engine) {
        GameMonthly.checkCanAdvance(state, expectedMonth);
        if (!state.pendingAugments().isEmpty()) {
            throw new MonthException(MonthException.Reason.AUGMENT_REQUIRED, "이번 달 증강을 먼저 선택해 주세요.");
        }
        int targetMonth = expectedMonth + 1;
        var basePrices = engine.calculate(seed, targetMonth, state.assets());
        var marketEvent = MarketEventCatalog.pickEvent(seed, targetMonth, state.eventHistory());
        var prices = MarketEventCatalog.applyEffects(state.assets(), basePrices, marketEvent);
        var surprise = TurnEventCatalog.rollSurpriseEvent(seed, expectedMonth);
        long cash = state.cash();
        var surprises = new ArrayList<>(state.eventChain().surpriseHistory());
        if (surprise != null) {
            long before = cash;
            cash = Math.max(0L, Math.addExact(cash, surprise.cashDelta()));
            surprises.add(new EventChainProgress.SurpriseOccurrence(surprise.id(), expectedMonth,
                    surprise.title(), surprise.description(), surprise.targetCategory(), surprise.rateDelta(), cash - before));
        }
        prices = TurnEventCatalog.applyAugmentsAndSurprise(state.assets(), prices, state.activeAugments(), surprise);
        var active = ageAugments(state.activeAugments());
        var discovered = NewsCatalog.discover(seed, expectedMonth, state.eventChain().discoveredNews());
        var specialHistory = new ArrayList<>(state.eventChain().specialEventHistory());
        int skipped = 0;
        for (var event : SpecialEventCatalog.ready(discovered, specialHistory, Set.of())) {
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
                new EventChainProgress.Transition(expectedMonth, targetMonth + skipped, skipped));
        var cashApplied = state.withTurnState(cash, List.of(), active, chain);
        var advanced = GameMonthly.advance(cashApplied, expectedMonth, prices, marketEvent);
        if (skipped > 0) {
            // Generate real snapshots, without rolling news, surprise, market event or augment choices.
            var skipPrices = engine.calculate(seed, advanced.currentMonth() + 1, advanced.assets());
            skipPrices = TurnEventCatalog.applyAugmentsAndSurprise(advanced.assets(), skipPrices, advanced.activeAugments(), null);
            advanced = GameMonthly.advance(advanced, advanced.currentMonth(), skipPrices);
            advanced = advanced.withTurnState(advanced.cash(), List.of(), ageAugments(advanced.activeAugments()), chain);
        }
        var choices = advanced.status() == GameStatus.PLAYING
                ? TurnEventCatalog.rollThreeAugments(seed, advanced.currentMonth()) : List.<AugmentOption>of();
        return advanced.withTurnState(advanced.cash(), choices, advanced.activeAugments(), chain);
    }

    private static List<ActiveAugment> ageAugments(List<ActiveAugment> active) {
        return active.stream().map(ActiveAugment::decrementMonth).filter(augment -> !augment.isExpired()).toList();
    }
}
