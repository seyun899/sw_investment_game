package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class NormalEventTest {
    private static final GameTurn.PriceCalculator FLAT = (seed, month, assets) -> assets.stream()
            .collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));

    private long quietSeed() {
        for (long seed = 0; seed < 1000; seed++) {
            var news = NewsCatalog.discover(seed, 2, NewsCatalog.discover(seed, 1, java.util.Map.of()));
            if (TurnEventCatalog.rollSurpriseEvent(seed, 1) == null && TurnEventCatalog.rollSurpriseEvent(seed, 2) == null
                    && SpecialEventCatalog.ready(news, List.of(), Set.of()).isEmpty()) return seed;
        }
        throw new AssertionError("No isolated test seed");
    }

    @Test
    void offersThreeCatalogEventsWithoutApplyingOrRecordingAnAutomaticFourthEvent() {
        long seed = quietSeed();
        var initial = EventChainTest.initial(seed);
        var waiting = GameTurn.advance(initial, seed, 1, FLAT);
        assertThat(initial.pendingAugments()).isEmpty();
        assertThat(waiting.eventHistory()).isEmpty();
        assertThat(waiting.marketEvent().eventId()).isNull();
        assertThat(waiting.assets()).extracting(GameProgress.Asset::price).containsOnly(10000L);
        assertThat(waiting.pendingAugments()).hasSize(3).allSatisfy(option -> {
            assertThat(option.effectType()).isEqualTo(AugmentOption.EffectType.NORMAL_EVENT);
            assertThat(MarketEventCatalog.all()).contains(option.normalEvent());
            assertThat(option.id()).isEqualTo(option.normalEvent().id());
        });
        assertThat(waiting.pendingAugments().stream().map(AugmentOption::id).distinct()).hasSize(3);
        assertThat(MarketEventCatalog.choices(seed, 2, List.of())).isEqualTo(waiting.pendingAugments());
    }

    @Test
    void selectionRecordsTheSameCardAndAppliesOnlyItsEffectsOnceAtSettlement() throws Exception {
        long seed = quietSeed();
        var waiting = GameTurn.advance(EventChainTest.initial(seed), seed, 1, FLAT);
        var definition = MarketEventCatalog.all().stream().filter(event -> event.id().equals("general-ai")).findFirst().orElseThrow();
        waiting = waiting.withTurnState(waiting.cash(), List.of(AugmentOption.fromNormalEvent(definition)), List.of(), waiting.eventChain());
        var chosen = GameTurn.selectAugment(waiting, 2, definition.id());
        assertThat(chosen.currentMonth()).isEqualTo(2);
        assertThat(chosen.histories()).isEqualTo(waiting.histories());
        assertThat(chosen.eventHistory()).containsExactly(GameProgress.OccurredEvent.from(2, definition));
        assertThat(chosen.marketEvent().eventId()).isEqualTo(definition.id());
        assertThat(chosen.activeAugments().getFirst().normalEvent()).isEqualTo(definition);
        var restored = new ObjectMapper().readValue(new ObjectMapper().writeValueAsString(chosen), GameProgress.class);
        assertThat(restored).isEqualTo(chosen);
        assertThatThrownBy(() -> GameTurn.selectAugment(restored, 2, definition.id())).isInstanceOf(MonthException.class);
        var settled = GameTurn.advance(restored, seed, 2, FLAT);
        assertThat(settled.assets().getFirst().price()).isEqualTo(11000);
        assertThat(settled.assets().get(2).price()).isEqualTo(10750);
        assertThat(settled.eventHistory()).isEqualTo(chosen.eventHistory());
        assertThat(settled.activeAugments()).isEmpty();
        assertThat(settled.pendingAugments()).noneMatch(option -> option.id().equals(definition.id()));
    }

    @Test
    void convertsOnlyUnselectedLegacyChoicesDeterministicallyAndPreservesEarnedEffects() {
        long seed = quietSeed();
        var month2 = GameTurn.advance(EventChainTest.initial(seed), seed, 1, FLAT);
        var legacy = new AugmentOption("aug-seed-grant", "지원금", "", AugmentOption.EffectType.CASH_BONUS, null, new BigDecimal("500000"), 0);
        var earned = new ActiveAugment("earned", "기존 선택", "", AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 2);
        var saved = month2.withTurnState(month2.cash(), List.of(legacy), List.of(earned), month2.eventChain());
        var prepared = GameTurn.prepareChoices(saved, seed);
        assertThat(prepared.pendingAugments()).hasSize(3).allMatch(option -> option.normalEvent() != null);
        assertThat(GameTurn.prepareChoices(saved, seed)).isEqualTo(prepared);
        assertThat(GameTurn.prepareChoices(prepared, seed)).isSameAs(prepared);
        assertThat(saved.pendingAugments()).containsExactly(legacy);
        assertThat(prepared.activeAugments()).containsExactly(earned);
        assertThat(prepared.cash()).isEqualTo(saved.cash());
        assertThat(prepared.histories()).isEqualTo(saved.histories());
        assertThat(prepared.eventHistory()).isEqualTo(saved.eventHistory());
    }
    @Test
    void expandedCardsApplyTheirPublishedDurationAndPayImmediateCashOnce() {
        long seed = quietSeed();
        var initial = EventChainTest.initial(seed);
        var waiting = GameTurn.advance(initial, seed, 1, FLAT);
        for (String id : List.of("aug-bonus-cash-large", "aug-market-tailwind-long")) {
            var event = MarketEventCatalog.all().stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
            var card = AugmentOption.fromNormalEvent(event);
            var offered = waiting.withTurnState(waiting.cash(), List.of(card), List.of(), waiting.eventChain());
            var selected = GameTurn.selectAugment(offered, 2, id);
            assertThat(selected.eventHistory().getLast().eventId()).isEqualTo(id);
            if (id.equals("aug-bonus-cash-large")) {
                assertThat(selected.cash()).isEqualTo(waiting.cash() + 1_000_000);
                assertThat(selected.activeAugments()).isEmpty();
            } else {
                assertThat(selected.activeAugments().getFirst().remainingMonths()).isEqualTo(3);
                var advanced = GameTurn.advance(selected, seed, 2, FLAT);
                assertThat(advanced.assets().getFirst().price()).isGreaterThan(selected.assets().getFirst().price());
                assertThat(advanced.activeAugments().getFirst().remainingMonths()).isEqualTo(2);
            }
        }
    }
}
