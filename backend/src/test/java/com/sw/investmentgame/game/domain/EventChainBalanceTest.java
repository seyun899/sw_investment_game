package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.game.api.GameResponse;
import com.sw.investmentgame.game.persistence.GameEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class EventChainBalanceTest {
    private static final GameTurn.PriceCalculator FLAT = (seed, month, assets) -> assets.stream()
            .collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));

    @Test
    void simulatesOneThousandSeedsAndComparesPassivePortfolioWithSameCalendarWithoutSpecialEffects() throws Exception {
        int samples = 1000, newsCount = 0, events = 0, skips = 0, firstMonthTotal = 0;
        int gamesWithEvents = 0, allEvents = 0, simultaneousTurns = 0, closingTurns = 0;
        double finalReturn = 0, controlReturn = 0;
        var frequency = new LinkedHashMap<String, Integer>();
        SpecialEventCatalog.all().forEach(event -> frequency.put(event.id(), 0));
        var mapper = new ObjectMapper();
        Path target = Path.of("target"); Files.createDirectories(target);
        boolean previewWritten = false;
        for (long seed = 0; seed < samples; seed++) {
            var state = EventChainTest.initial(seed);
            for (var asset : state.assets()) state = GameTrading.execute(state, asset.id(), "buy", 125);
            var control = state;
            while (state.status() == GameStatus.PLAYING) {
                int month = state.currentMonth();
                var before = state;
                int beforeCount = state.eventChain().specialEventHistory().size();
                state = GameTurn.advance(state, seed, month, FLAT);
                closingTurns++;
                if (state.eventChain().specialEventHistory().size() - beforeCount > 1) simultaneousTurns++;

                // Paired control: same market events, surprise rolls, augments and skipped calendar;
                // only special-event price and cash effects are omitted. No trading after January.
                var event = MarketEventCatalog.pickEvent(seed, month + 1, before.eventHistory());
                var surprise = TurnEventCatalog.rollSurpriseEvent(seed, month);
                var prices = MarketEventCatalog.applyEffects(control.assets(), FLAT.calculate(seed, month + 1, control.assets()), event);
                prices = TurnEventCatalog.applyAugmentsAndSurprise(control.assets(), prices, before.activeAugments(), surprise);
                long cash = Math.max(0, control.cash() + (surprise == null ? 0 : surprise.cashDelta()));
                control = GameMonthly.advance(control.withTurnState(cash, List.of(), List.of(), EventChainProgress.empty()), month, prices, event);
                if (state.eventChain().lastTransition().extraMonthsSkipped() > 0) {
                    var aged = before.activeAugments().stream().map(ActiveAugment::decrementMonth).filter(augment -> !augment.isExpired()).toList();
                    var skipPrices = TurnEventCatalog.applyAugmentsAndSurprise(control.assets(), FLAT.calculate(seed, control.currentMonth() + 1, control.assets()), aged, null);
                    control = GameMonthly.advance(control, control.currentMonth(), skipPrices);
                }
                if (!previewWritten && state.status() == GameStatus.PLAYING && state.eventChain().specialEventHistory().size() >= 2) {
                    Files.writeString(target.resolve("chain-preview.json"), mapper.writeValueAsString(GameResponse.from(
                            new GameEntity(UUID.fromString("11111111-2222-4333-8444-555555555555"), seed, state))));
                    previewWritten = true;
                }
                if (!state.pendingAugments().isEmpty()) {
                    var choice = state.pendingAugments().stream().filter(option -> option.effectType() != AugmentOption.EffectType.CASH_BONUS).findFirst().orElseThrow();
                    state = GameTurn.selectAugment(state, state.currentMonth(), choice.id());
                }
            }
            assertThat(state.currentMonth()).isEqualTo(12);
            assertThat(state.histories().values()).allSatisfy(history -> assertThat(history).hasSize(12));
            assertThat(state.performanceHistory()).hasSize(12);
            newsCount += state.eventChain().discoveredNews().size();
            var occurred = state.eventChain().specialEventHistory();
            events += occurred.size();
            if (!occurred.isEmpty()) { gamesWithEvents++; firstMonthTotal += occurred.getFirst().month(); }
            if (occurred.size() == SpecialEventCatalog.all().size()) allEvents++;
            for (var occurrence : occurred) {
                frequency.compute(occurrence.eventId(), (id, count) -> count + 1);
                skips += occurrence.extraMonthsSkipped();
            }
            assertThat(occurred.stream().map(EventChainProgress.SpecialOccurrence::eventId).distinct().count()).isEqualTo(occurred.size());
            finalReturn += Portfolio.evaluate(state).returnRate().doubleValue();
            controlReturn += Portfolio.evaluate(control).returnRate().doubleValue();
        }
        var report = new LinkedHashMap<String, Object>();
        report.put("seeds", samples);
        report.put("averageNews", newsCount / (double) samples);
        report.put("averageSpecialEvents", events / (double) samples);
        report.put("gamesWithEvents", gamesWithEvents);
        report.put("gamesWithAllEvents", allEvents);
        report.put("averageFirstEventMonth", firstMonthTotal / (double) gamesWithEvents);
        report.put("eventFrequency", frequency);
        report.put("forcedMonths", skips);
        report.put("simultaneousEventTurns", simultaneousTurns);
        report.put("closingTurns", closingTurns);
        report.put("averageFinalReturnPercent", finalReturn / samples);
        report.put("averageControlReturnPercent", controlReturn / samples);
        report.put("averageSpecialEffectReturnPercentagePoints", (finalReturn - controlReturn) / samples);
        Files.writeString(target.resolve("special-event-balance.json"), mapper.writerWithDefaultPrettyPrinter().writeValueAsString(report));
        assertThat(events / (double) samples).isBetween(1.0, 6.5);
        assertThat(gamesWithEvents).isGreaterThan(800);
        assertThat(allEvents).isLessThan(200);
        assertThat(frequency.values()).allSatisfy(count -> assertThat(count).isGreaterThan(100));
    }
}
