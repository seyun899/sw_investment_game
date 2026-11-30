package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sw.investmentgame.game.api.GameResponse;
import com.sw.investmentgame.game.persistence.GameEntity;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class EventChainTest {
    private static final GameTurn.PriceCalculator FLAT = (seed, month, assets) -> assets.stream()
            .collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));

    static GameProgress initial(long seed) {
        var categories = List.of("기술", "외계 교류", "에너지", "자원", "여행", "방산", "바이오", "건설");
        var catalog = new ArrayList<AssetCatalogItem>();
        for (int i = 0; i < categories.size(); i++) {
            catalog.add(new AssetCatalogItem(i + 1, "T" + i, "종목" + i, categories.get(i), 10000,
                    new BigDecimal("-5"), new BigDecimal("5")));
        }
        return GameProgress.start(new GameFactory(UUID::randomUUID, () -> seed).create(), catalog);
    }

    static GameProgress withNews(GameProgress state, List<String> ids) {
        var discovered = new LinkedHashMap<String, Integer>();
        ids.forEach(id -> discovered.putIfAbsent(id, 1));
        return state.withTurnState(state.cash(), state.pendingAugments(), state.activeAugments(),
                new EventChainProgress(discovered, List.of(), List.of(), null));
    }

    @Test
    void requiresSpecificDistinctNewsInAnyOrderAndDoesNotConsumeCommonNews() {
        assertThat(NewsCatalog.all()).hasSize(18);
        assertThat(SpecialEventCatalog.all()).hasSize(8);
        assertThat(SpecialEventCatalog.all()).allSatisfy(event -> assertThat(event.requiredNewsIds()).hasSize(3));
        assertThat(SpecialEventCatalog.ready(Map.of("n01", 1, "n08", 2, "n17", 3), List.of(), Set.of())).isEmpty();
        assertThat(SpecialEventCatalog.ready(Map.of("n01", 1, "n02", 2), List.of(), Set.of())).isEmpty();
        var news = Map.of("n03", 1, "n01", 3, "n02", 2, "n04", 2, "n05", 3);
        assertThat(SpecialEventCatalog.ready(news, List.of(), Set.of())).extracting(SpecialEventCatalog.SpecialEvent::id)
                .containsExactly("s01", "s02");
        var occurred = new EventChainProgress.SpecialOccurrence("s01", 3, List.of("n01", "n02", "n03"), List.of(), 0, 1, List.of());
        assertThat(SpecialEventCatalog.ready(news, List.of(occurred), Set.of())).extracting(SpecialEventCatalog.SpecialEvent::id)
                .containsExactly("s02");
        assertThat(news).containsKey("n02");
        assertThat(SpecialEventCatalog.all().stream().filter(event -> event.requiredNewsIds().contains("n06")))
                .extracting(SpecialEventCatalog.SpecialEvent::id).containsExactly("s03", "s05");
    }

    @Test
    void newsIsDeterministicUniqueInformationWithoutEconomyOrGrade() throws Exception {
        var mapper = new ObjectMapper();
        String definition = mapper.writeValueAsString(NewsCatalog.all());
        assertThat(definition).doesNotContain("grade", "effect", "cash", "rate", "rarity");
        var source = initial(44);
        Map<String, Integer> facts = Map.of();
        for (int month = 1; month <= 11; month++) {
            var next = NewsCatalog.discover(44, month, facts);
            assertThat(next).containsAllEntriesOf(facts);
            assertThat(next.size() - facts.size()).isBetween(1, 2);
            assertThat(NewsCatalog.discover(44, month, facts)).isEqualTo(next);
            facts = next;
        }
        assertThat(source.cash()).isEqualTo(10_000_000);
        assertThat(source.eventChain().discoveredNews()).isEmpty();
        assertThat(NewsCatalog.discover(44, 12, facts).size()).isLessThanOrEqualTo(18);
    }

    @Test
    void closesTurnBeforeOfferingNextMonthsAugmentAndBlocksTradingUntilSelection() {
        var first = initial(5);
        assertThat(first.pendingAugments()).isEmpty();
        var next = GameTurn.advance(first, 5, 1, FLAT);
        assertThat(next.currentMonth()).isEqualTo(2);
        assertThat(next.pendingAugments()).hasSize(3);
        assertThat(next.eventChain().discoveredNews().values()).allMatch(month -> month == 1);
        assertThatThrownBy(() -> GameTrading.execute(next, "1", "buy", 1)).isInstanceOfSatisfying(TradeException.class,
                error -> assertThat(error.getReason()).isEqualTo(TradeException.Reason.AUGMENT_REQUIRED));
        assertThatThrownBy(() -> GameTurn.advance(next, 5, 2, FLAT)).isInstanceOfSatisfying(MonthException.class,
                error -> assertThat(error.getReason()).isEqualTo(MonthException.Reason.AUGMENT_REQUIRED));
        assertThatThrownBy(() -> GameTurn.selectAugment(next, 2, "not-offered")).isInstanceOf(MonthException.class);
        var selected = GameTurn.selectAugment(next, 2, next.pendingAugments().getFirst().id());
        assertThat(selected.currentMonth()).isEqualTo(2);
        assertThat(selected.eventChain()).isEqualTo(next.eventChain());
        assertThat(selected.histories()).isEqualTo(next.histories());
        assertThat(GameTrading.execute(selected, "1", "buy", 1).eventChain()).isEqualTo(next.eventChain());
        assertThatThrownBy(() -> GameTurn.selectAugment(selected, 2, next.pendingAugments().getFirst().id())).isInstanceOf(MonthException.class);
        assertThatThrownBy(() -> GameTurn.advance(selected, 5, 1, FLAT)).isInstanceOfSatisfying(MonthException.class,
                error -> assertThat(error.getReason()).isEqualTo(MonthException.Reason.MONTH_MISMATCH));
    }

    @Test
    void cashAugmentCannotBeAppliedTwiceAndSelectionDoesNotCallEngine() {
        var state = initial(1);
        var choice = new AugmentOption("cash", "지원금", "지급", AugmentOption.EffectType.CASH_BONUS, null, new BigDecimal("500000"), 0);
        var waiting = state.withTurnState(state.cash(), List.of(choice), List.of(), state.eventChain());
        var selected = GameTurn.selectAugment(waiting, 1, "cash");
        assertThat(selected.cash()).isEqualTo(10_500_000);
        assertThat(selected.performanceHistory()).isEqualTo(waiting.performanceHistory());
        assertThatThrownBy(() -> GameTurn.selectAugment(selected, 1, "cash")).isInstanceOf(MonthException.class);
    }

    @Test
    void augmentsApplyBeforeExpiryAndStandaloneSurpriseAlsoChangesPrices() {
        var state = initial(2);
        var oneMonth = new ActiveAugment("once", "한 달", "", AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 1);
        var active = state.withTurnState(state.cash(), List.of(), List.of(oneMonth), state.eventChain());
        var result = GameTurn.advance(active, 2, 1, FLAT);
        assertThat(result.activeAugments()).isEmpty();
        var normal = GameTurn.advance(state, 2, 1, FLAT);
        assertThat(result.assets().getFirst().price()).isGreaterThan(normal.assets().getFirst().price());
        var standalone = new TurnEventCatalog.SurpriseEvent("test", "test", "", TurnEventCatalog.SurpriseMode.STANDALONE,
                "기술", new BigDecimal("-0.01"), 0);
        assertThat(TurnEventCatalog.applyAugmentsAndSurprise(state.assets(), FLAT.calculate(2, 2, state.assets()), List.of(), standalone).get("1"))
                .isEqualTo(9900);
        var twoMonths = new ActiveAugment("twice", "두 달", "", AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 2);
        var month2 = GameTurn.advance(state.withTurnState(state.cash(), List.of(), List.of(twoMonths), state.eventChain()), 2, 1, FLAT);
        assertThat(month2.activeAugments().getFirst().remainingMonths()).isEqualTo(1);
        var selected = GameTurn.selectAugment(month2, 2, month2.pendingAugments().getFirst().id());
        var month3 = GameTurn.advance(selected, 2, 2, FLAT);
        assertThat(month3.activeAugments()).noneMatch(augment -> augment.id().equals("twice"));
    }

    @Test
    void simultaneousSpecialsApplyAllEffectsAndSkipOneRealMonthWithNoExtraRolls() {
        var start = withNews(initial(7), NewsCatalog.all().stream().map(NewsCatalog.News::id).toList());
        var calls = new AtomicInteger();
        var advanced = GameTurn.advance(start, 7, 1, (seed, month, assets) -> { calls.incrementAndGet(); return FLAT.calculate(seed, month, assets); });
        assertThat(advanced.currentMonth()).isEqualTo(3);
        assertThat(calls.get()).isEqualTo(2);
        assertThat(advanced.eventChain().specialEventHistory()).hasSize(8);
        assertThat(advanced.eventChain().specialEventHistory().stream().mapToInt(EventChainProgress.SpecialOccurrence::extraMonthsSkipped).sum()).isEqualTo(1);
        assertThat(advanced.eventChain().specialEventHistory()).allSatisfy(item -> {
            assertThat(item.month()).isEqualTo(1);
            assertThat(item.priceChanges()).isNotEmpty();
        });
        long surpriseCash = advanced.eventChain().surpriseHistory().stream().mapToLong(EventChainProgress.SurpriseOccurrence::cashDelta).sum();
        assertThat(advanced.cash()).isEqualTo(start.cash() + 600_000 + surpriseCash + Math.round((start.cash() + surpriseCash) * 0.005));
        assertThat(advanced.eventChain().discoveredNews()).isEqualTo(start.eventChain().discoveredNews());
        assertThat(advanced.eventHistory()).isEmpty();
        assertThat(advanced.histories().values()).allSatisfy(history -> assertThat(history).extracting(GameProgress.PricePoint::month).containsExactly(1, 2, 3));
        assertThat(advanced.performanceHistory()).extracting(GameProgress.MonthlyPerformance::month).containsExactly(1, 2, 3);
        assertThat(advanced.eventChain().lastTransition()).isEqualTo(new EventChainProgress.Transition(1, 3, 1));
        var chosen = GameTurn.selectAugment(advanced, 3, advanced.pendingAugments().getFirst().id());
        var again = GameTurn.advance(chosen, 7, 3, FLAT);
        assertThat(again.eventChain().specialEventHistory()).isEqualTo(advanced.eventChain().specialEventHistory());
        assertThat(again.currentMonth()).isEqualTo(4);
    }

    @Test
    void disasterActuallyReducesPricesAndPortfolioAndAgesAugmentsDuringSkippedMonth() {
        var start = withNews(initial(22), List.of("n01", "n02", "n03"));
        start = GameTrading.execute(start, "1", "buy", 100);
        var augment = new ActiveAugment("two", "두 달", "", AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 2);
        start = start.withTurnState(start.cash(), List.of(), List.of(augment), start.eventChain());
        var advanced = GameTurn.advance(start, 22, 1, FLAT);
        var special = advanced.eventChain().specialEventHistory().getFirst();
        assertThat(special.eventId()).isEqualTo("s01");
        assertThat(special.priceChanges()).allSatisfy(change -> assertThat(change.after()).isLessThan(change.before()));
        assertThat(advanced.activeAugments()).isEmpty();
        assertThat(advanced.performanceHistory().getLast().totalAssets()).isEqualByComparingTo(Portfolio.evaluate(advanced).totalAssets());
    }

    @Test
    void finalSettlementAppliesEventsButCannotSkipBeyondTwelveOrOfferNewAugments() {
        var state = initial(8);
        for (int month = 1; month < 11; month++) state = GameMonthly.advance(state, month, FLAT.calculate(8, month + 1, state.assets()));
        state = withNews(state, NewsCatalog.all().stream().map(NewsCatalog.News::id).toList());
        var finalState = GameTurn.advance(state, 8, 11, FLAT);
        assertThat(finalState.currentMonth()).isEqualTo(12);
        assertThat(finalState.status()).isEqualTo(GameStatus.FINISHED);
        assertThat(finalState.eventChain().specialEventHistory()).hasSize(8).allSatisfy(event -> assertThat(event.extraMonthsSkipped()).isZero());
        assertThat(finalState.pendingAugments()).isEmpty();
        assertThat(finalState.histories().values()).allSatisfy(history -> assertThat(history).hasSize(12));
        assertThat(finalState.performanceHistory()).hasSize(12);
        assertThatThrownBy(() -> GameTurn.advance(finalState, 8, 12, FLAT)).isInstanceOf(MonthException.class);
        assertThatThrownBy(() -> GameTurn.selectAugment(finalState, 12, "anything")).isInstanceOf(MonthException.class);
    }

    @Test
    void activeAugmentJsonRoundTripsAndIgnoresLegacyDerivedExpiredField() throws Exception {
        var mapper = new ObjectMapper();
        var state = initial(9);
        var active = new ActiveAugment("saved", "저장된 증강", "두 번 적용", AugmentOption.EffectType.ALL_RATE_BONUS,
                null, new BigDecimal("0.01"), 2);
        state = state.withTurnState(state.cash(), List.of(), List.of(active), state.eventChain());
        String json = mapper.writeValueAsString(state);
        assertThat(json).doesNotContain("expired");
        assertThat(mapper.readValue(json, GameProgress.class)).isEqualTo(state);
        ObjectNode old = mapper.valueToTree(state);
        ((ObjectNode) old.path("activeAugments").get(0)).put("expired", false);
        var restored = mapper.treeToValue(old, GameProgress.class);
        assertThat(restored.activeAugments()).containsExactly(active);
        assertThat(GameTurn.advance(restored, 9, 1, FLAT).activeAugments().getFirst().remainingMonths()).isEqualTo(1);
    }

    @Test
    void savesRoundTripAndOldCountersNeverBecomeNewsAndHiddenApiDoesNotLeakTitles() throws Exception {
        var mapper = new ObjectMapper();
        var state = initial(9);
        ObjectNode old = mapper.valueToTree(state);
        old.remove("eventChain"); old.remove("pendingAugments"); old.remove("activeAugments");
        old.put("newsTriggerCount", 99);
        var restored = mapper.treeToValue(old, GameProgress.class);
        assertThat(restored.eventChain()).isEqualTo(EventChainProgress.empty());
        var entity = new GameEntity(UUID.randomUUID(), 9, restored);
        String hiddenResponse = mapper.writeValueAsString(GameResponse.from(entity));
        assertThat(hiddenResponse).doesNotContain("궤도 파편 연쇄 재난", "소행성 궤도 오차 관측", "weight", "requiredQuestId");
        var advanced = GameTurn.advance(withNews(state, List.of("n01", "n02", "n03")), 9, 1, FLAT);
        var roundTrip = mapper.readValue(mapper.writeValueAsString(advanced), GameProgress.class);
        assertThat(roundTrip).isEqualTo(advanced);
        var selected = GameTurn.selectAugment(roundTrip, roundTrip.currentMonth(), roundTrip.pendingAugments().getFirst().id());
        var traded = GameTrading.execute(selected, "1", "buy", 1);
        assertThat(traded.eventChain()).isEqualTo(advanced.eventChain());
        assertThat(traded.activeAugments()).isEqualTo(selected.activeAugments());
        String revealed = mapper.writeValueAsString(GameResponse.from(new GameEntity(UUID.randomUUID(), 9, traded)));
        assertThat(revealed).contains("궤도 파편 연쇄 재난", "소행성 궤도 오차 관측");
    }
}
