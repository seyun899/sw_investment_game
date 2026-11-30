package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sw.investmentgame.game.api.GameResponse;
import com.sw.investmentgame.game.persistence.GameEntity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class QuestEventTest {
    private static final Set<String> COMPLETED = Set.of(QuestEventCatalog.PRIMARY_CAPITAL_QUEST);
    private static final GameTurn.PriceCalculator FLAT = (seed, month, assets) -> assets.stream()
            .collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));

    static long offeringSeed() {
        return java.util.stream.LongStream.range(0, 1000).filter(seed -> MarketEventCatalog.choices(seed, 2, List.of(), COMPLETED)
                .stream().anyMatch(option -> option.id().equals("q01"))
                && MarketEventCatalog.choices(seed, 2, List.of(), COMPLETED).stream().anyMatch(option -> !option.normalEvent().questEvent()))
                .findFirst().orElseThrow();
    }

    @Test
    void completedQuestAddsCardToTheSameThreeChoiceDrawAndUnselectedCardsRemainEligible() {
        int offers = 0;
        var offeredIds = new java.util.HashSet<String>();
        assertThat(QuestEventCatalog.all()).hasSize(6);
        for (long seed = 0; seed < 1000; seed++) {
            assertThat(MarketEventCatalog.choices(seed, 2, List.of())).noneMatch(option -> option.normalEvent().questEvent());
            assertThat(MarketEventCatalog.choices(seed, 2, List.of(), Set.of("other-quest")))
                    .noneMatch(option -> option.normalEvent().questEvent());
            var choices = MarketEventCatalog.choices(seed, 2, List.of(), COMPLETED);
            assertThat(choices).hasSize(3);
            assertThat(MarketEventCatalog.choices(seed, 2, List.of(), COMPLETED)).isEqualTo(choices);
            assertThat(choices.stream().map(AugmentOption::id).distinct()).hasSize(3);
            offers += choices.stream().filter(option -> option.normalEvent().questEvent()).count();
            choices.stream().filter(option -> option.normalEvent().questEvent()).map(AugmentOption::id).forEach(offeredIds::add);
        }
        // Six out of 29 cards, three drawn using the same shuffle: 0.62 quest cards per draw on average.
        assertThat(offers).isBetween(540, 700);
        assertThat(offeredIds).containsExactlyInAnyOrder("q01", "q02", "q03", "q04", "q05", "q06");
        var quest = QuestEventCatalog.all().getFirst();
        var selected = List.of(GameProgress.OccurredEvent.from(2, quest));
        assertThat(MarketEventCatalog.choices(offeringSeed(), 3, selected, COMPLETED)).noneMatch(option -> option.id().equals("q01"));
        assertThat(MarketEventCatalog.choices(offeringSeed(), 2, List.of(), COMPLETED)).anyMatch(option -> option.id().equals("q01"));
        var allSelected = java.util.stream.IntStream.range(0, 6)
                .mapToObj(index -> GameProgress.OccurredEvent.from(index + 2, QuestEventCatalog.all().get(index))).toList();
        assertThat(MarketEventCatalog.choices(offeringSeed(), 8, allSelected, COMPLETED))
                .noneMatch(option -> option.normalEvent().questEvent());
    }

    @Test
    void everyQuestCardUsesItsOwnCashBonusAndIndustryDirectionsAtOneSettlement() throws Exception {
        var mapper = new ObjectMapper();
        for (var event : QuestEventCatalog.all()) {
            var initial = EventChainTest.initial(0);
            var month2 = GameMonthly.advance(initial, 1, FLAT.calculate(0, 2, initial.assets()));
            var choices = List.of(AugmentOption.fromNormalEvent(event), AugmentOption.fromNormalEvent(MarketEventCatalog.all().get(0)),
                    AugmentOption.fromNormalEvent(MarketEventCatalog.all().get(1)));
            var waiting = month2.withTurnState(month2.cash(), choices, List.of(), month2.eventChain().withCompletedQuests(COMPLETED));
            var selected = GameTurn.selectAugment(waiting, 2, event.id());
            assertThat(selected.cash()).as(event.id() + " selection cash").isEqualTo(waiting.cash());
            selected = mapper.readValue(mapper.writeValueAsString(selected), GameProgress.class);
            assertThat(selected.activeAugments().getFirst().normalEvent()).isEqualTo(event);
            var settled = GameTurn.advance(selected, 0, 2, FLAT);
            var control = GameTurn.advance(selected.withTurnState(selected.cash(), List.of(), List.of(), selected.eventChain()), 0, 2, FLAT);
            assertThat(settled.cash() - control.cash()).as(event.id() + " settlement cash").isEqualTo(event.cashDelta() + Math.round(event.cashDelta() * 0.005));
            for (int index = 0; index < settled.assets().size(); index++) {
                var asset = settled.assets().get(index);
                long controlPrice = control.assets().get(index).price();
                int direction = MarketEventCatalog.findCategoryRate(event, asset.category()).signum();
                if (direction > 0) assertThat(asset.price()).as(event.id() + " " + asset.category()).isGreaterThan(controlPrice);
                else if (direction < 0) assertThat(asset.price()).as(event.id() + " " + asset.category()).isLessThan(controlPrice);
                else assertThat(asset.price()).as(event.id() + " unaffected " + asset.category()).isEqualTo(controlPrice);
            }
            assertThat(settled.activeAugments()).isEmpty();
            assertThat(settled.pendingAugments()).noneMatch(option -> option.id().equals(event.id()));
            assertThat(settled.eventHistory()).extracting(GameProgress.OccurredEvent::eventId).containsExactly(event.id());
        }
    }

    @Test
    void questUsesNormalSelectionHistoryAndAppliesPricesAndCashOnlyOnceAtSettlement() throws Exception {
        long seed = offeringSeed();
        var initial = EventChainTest.initial(seed);
        initial = initial.withTurnState(initial.cash(), List.of(), List.of(), initial.eventChain().withCompletedQuests(COMPLETED));
        var waiting = GameTurn.advance(initial, seed, 1, FLAT);
        assertThat(waiting.eventHistory()).isEmpty();
        assertThat(waiting.eventChain().specialEventHistory()).noneMatch(event -> event.eventId().equals("q01"));
        assertThat(waiting.pendingAugments()).hasSize(3).anyMatch(option -> option.id().equals("q01"));
        var chosen = GameTurn.selectAugment(waiting, 2, "q01");
        assertThat(chosen.cash()).isEqualTo(waiting.cash());
        assertThat(chosen.assets()).isEqualTo(waiting.assets());
        assertThat(chosen.currentMonth()).isEqualTo(2);
        assertThat(chosen.marketEvent().eventId()).isEqualTo("q01");
        assertThat(chosen.eventHistory()).extracting(GameProgress.OccurredEvent::eventId).containsExactly("q01");
        assertThat(chosen.activeAugments().getFirst().normalEvent().questEvent()).isTrue();
        var mapper = new ObjectMapper();
        var restored = mapper.readValue(mapper.writeValueAsString(chosen), GameProgress.class);
        assertThat(restored).isEqualTo(chosen);
        assertThatThrownBy(() -> GameTurn.selectAugment(restored, 2, "q01")).isInstanceOf(MonthException.class);
        var settled = GameTurn.advance(restored, seed, 2, FLAT);
        var control = GameTurn.advance(chosen.withTurnState(chosen.cash(), List.of(), List.of(), chosen.eventChain()), seed, 2, FLAT);
        assertThat(settled.cash() - control.cash()).isEqualTo(502_500);
        assertThat(settled.assets().getFirst().price()).isEqualTo(control.assets().getFirst().price() * 112 / 100);
        assertThat(settled.activeAugments()).isEmpty();
        assertThat(settled.pendingAugments()).noneMatch(option -> option.id().equals("q01"));
        assertThat(settled.performanceHistory().getLast().totalAssets()).isEqualByComparingTo(Portfolio.evaluate(settled).totalAssets());
        var next = GameTurn.selectAugment(settled, settled.currentMonth(), settled.pendingAugments().getFirst().id());
        var traded = GameTrading.execute(next, "1", "buy", 850);
        assertThat(traded.eventChain().completedQuestIds()).containsAll(COMPLETED);
        while (traded.status() == GameStatus.PLAYING) {
            if (!traded.pendingAugments().isEmpty()) traded = GameTurn.selectAugment(traded, traded.currentMonth(), traded.pendingAugments().getFirst().id());
            traded = GameTurn.advance(traded, seed, traded.currentMonth(), FLAT);
        }
        assertThat(traded.eventHistory().stream().filter(event -> event.eventId().equals("q01"))).hasSize(1);
    }

    @Test
    void ignoresUnselectedQuestAndLoadsLegacySavesWithoutUnlockingOrChangingOfferedCards() throws Exception {
        var mapper = new ObjectMapper();
        var initial = EventChainTest.initial(offeringSeed());
        ObjectNode old = mapper.valueToTree(initial);
        ((ObjectNode) old.get("eventChain")).remove("completedQuestIds");
        var restored = mapper.treeToValue(old, GameProgress.class);
        assertThat(restored.eventChain().completedQuestIds()).isEmpty();
        var locked = GameTurn.advance(restored, offeringSeed(), 1, FLAT);
        String publicJson = mapper.writeValueAsString(GameResponse.from(new GameEntity(UUID.randomUUID(), offeringSeed(), locked)));
        assertThat(publicJson).doesNotContain("primary-capital-goal", "성간 투자 프로젝트 초청", "questEvents");
        var completed = initial.withTurnState(initial.cash(), List.of(), List.of(), initial.eventChain().withCompletedQuests(COMPLETED));
        var offered = GameTurn.advance(completed, offeringSeed(), 1, FLAT);
        assertThat(GameTurn.prepareChoices(offered, offeringSeed())).isSameAs(offered);
        var normal = offered.pendingAugments().stream().filter(option -> !option.normalEvent().questEvent()).findFirst().orElseThrow();
        var chosen = GameTurn.selectAugment(offered, 2, normal.id());
        assertThat(chosen.eventHistory()).noneMatch(event -> event.eventId().equals("q01"));
        assertThat(chosen.activeAugments()).noneMatch(augment -> augment.normalEvent().questEvent());
        var oldDefinition = mapper.readValue("{\"id\":\"old\",\"grade\":1,\"title\":\"old\",\"description\":\"\",\"effects\":[]}", MarketEventCatalog.EventDefinition.class);
        assertThat(oldDefinition.questEvent()).isFalse();
        assertThat(oldDefinition.cashDelta()).isZero();
    }
}
