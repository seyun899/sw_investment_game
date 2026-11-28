package com.sw.investmentgame.game.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class MarketEventTest {

    @Test
    void picksDeterministicEventBySeedAndMonthAndAppliesCategoryEffects() {
        List<AssetCatalogItem> catalog = List.of(
                new AssetCatalogItem(1, "ANDT", "안드로메다 교역", "세계 교류", 100_000L, new BigDecimal("-10.00"), new BigDecimal("10.00")),
                new AssetCatalogItem(2, "GX100", "갤럭시 인덱스 ETF", "ETF", 10_000L, new BigDecimal("-5.00"), new BigDecimal("5.00"))
        );

        Game gameA = new GameFactory(UUID::randomUUID, () -> 12345L).create();
        Game gameB = new GameFactory(UUID::randomUUID, () -> 12345L).create();
        Game gameC = new GameFactory(UUID::randomUUID, () -> 99999L).create();

        var eventA2 = MarketEventCatalog.pickEvent(gameA.getSeed(), 2, List.of());
        var eventB2 = MarketEventCatalog.pickEvent(gameB.getSeed(), 2, List.of());
        var eventC2 = MarketEventCatalog.pickEvent(gameC.getSeed(), 2, List.of());

        assertEquals(eventA2.id(), eventB2.id());
        assertNotEquals(eventA2.id(), eventC2.id());

        var alienVisit = MarketEventCatalog.all().stream()
                .filter(e -> e.id().equals("alien-visit"))
                .findFirst()
                .orElseThrow();

        GameProgress start = GameProgress.start(gameA, catalog, List.of());
        Map<String, Long> basePrices = Map.of("1", 100_000L, "2", 10_000L);
        Map<String, Long> adjusted = MarketEventCatalog.applyEffects(start.assets(), basePrices, alienVisit);

        // alien-visit: 외계 교류(세계 교류) +4% -> 104,000원, ETF는 효과 없음 -> 10,000원
        assertEquals(104_000L, adjusted.get("1"));
        assertEquals(10_000L, adjusted.get("2"));

        GameProgress month2 = GameMonthly.advance(start, 1, adjusted, alienVisit);
        assertEquals("alien-visit", month2.marketEvent().eventId());
        assertEquals("외계 사절단 공식 방문", month2.marketEvent().title());
        assertEquals("2개월", month2.marketEvent().countdown());
        assertEquals(1, month2.eventHistory().size());
        assertEquals(2, month2.eventHistory().get(0).month());
        assertEquals("alien-visit", month2.eventHistory().get(0).eventId());
        assertTrue(month2.eventHistory().get(0).effects().stream()
                .anyMatch(eff -> eff.category().equals("외계 교류") && eff.rate().compareTo(new BigDecimal("0.04")) == 0));
    }

    @Test
    void avoidsRepeatingEventsAcrossConsecutiveMonths() {
        Game game = new GameFactory(UUID::randomUUID, () -> 777L).create();
        List<GameProgress.OccurredEvent> history = new java.util.ArrayList<>();
        for (int month = 2; month <= 12; month++) {
            var picked = MarketEventCatalog.pickEvent(game.getSeed(), month, history);
            assertNotNull(picked);
            assertTrue(history.stream().noneMatch(h -> h.eventId().equals(picked.id())));
            history.add(GameProgress.OccurredEvent.from(month, picked));
        }
        assertEquals(11, history.size());
    }
}