package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MergedProgressTest {
    @Test
    void activeAugmentsRoundTripAndAcceptPreviouslyStoredExpiredProperty() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var augment = state().activeAugments().getFirst();
        String json = mapper.writeValueAsString(augment);
        assertThat(json).doesNotContain("\"expired\"");
        assertThat(mapper.readValue(json, ActiveAugment.class)).isEqualTo(augment);
        String legacy = json.substring(0, json.length() - 1) + ",\"expired\":false}";
        assertThat(mapper.readValue(legacy, ActiveAugment.class)).isEqualTo(augment);
    }

    @Test
    void dantaTradingAndSettlementPreserveAugmentsAndUsage() {
        var initial = state();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> DantaTrading.start(initial, "1", 500, 1))
                .isInstanceOfSatisfying(TradeException.class, error -> assertThat(error.getReason()).isEqualTo(TradeException.Reason.AUGMENT_REQUIRED));
        var original = initial.withTurnState(initial.cash(), List.of(), initial.activeAugments(), initial.eventChain());
        var started = DantaTrading.start(original, "1", 500, 1);
        var traded = DantaTrading.trade(started, "buy", 100);
        var finished = DantaTrading.finish(traded, 120);

        assertThat(finished.cash()).isEqualTo(1020);
        assertThat(finished.dantaUsesMonth()).isEqualTo(2);
        assertThat(finished.dantaSession()).isNull();
        assertThat(finished.assets().getFirst().price()).isEqualTo(120);
        assertAugmentsPreserved(original, started);
        assertAugmentsPreserved(original, traded);
        assertAugmentsPreserved(original, finished);
    }

    @Test
    void regularTradingPreservesDantaUsageAndAugments() {
        var initial = state();
        var original = initial.withTurnState(initial.cash(), List.of(), initial.activeAugments(), initial.eventChain());
        var traded = GameTrading.execute(original, "1", "buy", 1);
        assertThat(traded.dantaUsesMonth()).isEqualTo(1);
        assertAugmentsPreserved(original, traded);
    }

    @Test
    void nextMonthResetsDantaUsageWithoutLosingAugments() {
        var original = state();
        var advanced = GameMonthly.advance(original, 1, Map.of("1", 110L), null);
        assertThat(advanced.currentMonth()).isEqualTo(2);
        assertThat(advanced.dantaUsesMonth()).isZero();
        assertThat(advanced.dantaSession()).isNull();
        assertAugmentsPreserved(original, advanced);
    }

    private static void assertAugmentsPreserved(GameProgress original, GameProgress updated) {
        assertThat(updated.pendingAugments()).isEqualTo(original.pendingAugments());
        assertThat(updated.activeAugments()).isEqualTo(original.activeAugments());
        assertThat(updated.newsTriggerCount()).isEqualTo(2);
    }

    private static GameProgress state() {
        var option = new AugmentOption("test", "증강", "설명",
                AugmentOption.EffectType.ALL_RATE_BONUS, null, BigDecimal.ONE, 3);
        return new GameProgress(1, 1, 12, 1000, 1000, GameStatus.PLAYING,
                List.of(new GameProgress.Asset("1", "TEST", "종목", "기술", 100, BigDecimal.ZERO)),
                Map.of(), Map.of("1", List.of(new GameProgress.PricePoint(1, 100))), List.of(),
                List.of(), GameProgress.MarketEvent.initial(), List.of(),
                1, null, List.of(option), List.of(option.toActive()), 2);
    }
}
