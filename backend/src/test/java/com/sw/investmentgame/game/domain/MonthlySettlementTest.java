package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlySettlementTest {
    @Test
    void sellingPreviouslyAppreciatedSharesDoesNotCountOldProfitAgain() {
        var bought = GameTrading.execute(MonthlySettlement.initialize(state(1000)), "1", "buy", 2);
        var advanced = GameMonthly.advance(bought, 1, Map.of("1", 150L), null);
        var first = MonthlySettlement.closeMonth(advanced);
        var state = MonthlySettlement.acknowledge(first, MonthlySettlement.pending(first).id());
        state = GameTrading.execute(state, "1", "sell", 2);
        var report = MonthlySettlement.pending(MonthlySettlement.closeMonth(
                GameMonthly.advance(state, 2, Map.of("1", 150L), null)));
        assertThat(report.totalChange()).isZero();
        assertThat(report.stockProfit()).isZero();
        assertThat(report.realizedProfit()).isEqualByComparingTo("100");
        assertThat(report.unrealizedChange()).isEqualByComparingTo("-100");
        assertThat(report.positions()).singleElement().satisfies(position -> {
            assertThat(position.previousQuantity()).isEqualTo(2);
            assertThat(position.quantity()).isZero();
            assertThat(position.valueChange()).isEqualByComparingTo("-300");
        });
    }

    @Test
    void reconcilesTradingDantaCashAndPriceEffectsWithoutDoubleCounting() {
        var state = MonthlySettlement.initialize(state(1000));
        state = GameTrading.execute(state, "1", "buy", 2);
        state = DantaTrading.start(state, "1", 200, 1);
        state = DantaTrading.trade(state, "buy", 100);
        state = DantaTrading.finish(state, 150); // +50 day trade; main shares also reprice to 150.
        assertThat(state.settlementBook().baseline().totalAssets()).isEqualByComparingTo("1000");
        state = GameTrading.execute(state, "1", "sell", 1); // realized +50; retain one share.
        state = MonthlySettlement.recordCash(state, "지원금", 200);
        state = withCash(state, state.cash() + 200);
        state = GameMonthly.advance(state, 1, Map.of("1", 120L), null);
        var closed = MonthlySettlement.closeMonth(state);
        var report = MonthlySettlement.pending(closed);
        assertThat(report.totalAssets()).isEqualByComparingTo("1320");
        assertThat(report.totalChange()).isEqualByComparingTo("320");
        assertThat(report.stockProfit()).isEqualByComparingTo("70");
        assertThat(report.realizedProfit()).isEqualByComparingTo("50");
        assertThat(report.unrealizedChange()).isEqualByComparingTo("20");
        assertThat(report.dantaProfit()).isEqualByComparingTo("50");
        assertThat(report.cashChange()).isEqualByComparingTo("200");
        assertThat(report.positions()).singleElement().satisfies(position -> {
            assertThat(position.previousQuantity()).isZero();
            assertThat(position.quantity()).isEqualTo(1);
        });
        var acknowledged = MonthlySettlement.acknowledge(closed, report.id());
        assertThat(MonthlySettlement.pending(acknowledged)).isNull();
        assertThat(acknowledged.settlementBook().dantaResults()).isEmpty();
        assertThat(acknowledged.settlementBook().cashEntries()).isEmpty();
        assertThat(acknowledged.settlementBook().baseline().totalAssets()).isEqualByComparingTo("1320");
    }

    @Test
    void capturesFullySoldPositionsAndNegativeDantaAndCash() {
        var state = GameTrading.execute(MonthlySettlement.initialize(state(1000)), "1", "buy", 2);
        state = GameTrading.execute(state, "1", "sell", 2);
        state = DantaTrading.start(state, "1", 100, 1);
        state = DantaTrading.trade(state, "buy", 100);
        state = DantaTrading.finish(state, 50);
        state = MonthlySettlement.recordCash(state, "차감", -100);
        state = withCash(state, state.cash() - 100);
        var report = MonthlySettlement.pending(MonthlySettlement.closeMonth(
                GameMonthly.advance(state, 1, Map.of("1", 50L), null)));
        assertThat(report.totalChange()).isEqualByComparingTo("-150");
        assertThat(report.stockProfit()).isEqualByComparingTo("0");
        assertThat(report.dantaProfit()).isEqualByComparingTo("-50");
        assertThat(report.cashChange()).isEqualByComparingTo("-100");
        assertThat(report.positions()).singleElement().satisfies(position -> assertThat(position.quantity()).isZero());
    }

    @Test
    void canceledDantaDoesNotBecomeProfitAndZeroBaselineHasFiniteRate() {
        var original = MonthlySettlement.initialize(state(1000));
        var canceled = DantaTrading.cancel(DantaTrading.start(original, "1", 100, 1));
        assertThat(canceled.settlementBook().dantaResults()).isEmpty();
        assertThat(canceled.cash()).isEqualTo(original.cash());
        var zero = MonthlySettlement.initialize(state(0));
        var report = MonthlySettlement.pending(MonthlySettlement.closeMonth(
                GameMonthly.advance(zero, 1, Map.of("1", 100L), null)));
        assertThat(report.changeRate()).isZero();
        assertThat(report.positions()).isEmpty();
    }

    @Test
    void oldSavesStartPartialAndReportsRoundTripWithAcknowledgement() throws Exception {
        var mapper = new ObjectMapper();
        var json = mapper.valueToTree(state(1000));
        ((com.fasterxml.jackson.databind.node.ObjectNode) json).remove("settlementBook");
        var restored = mapper.treeToValue(json, GameProgress.class);
        var state = MonthlySettlement.ensure(restored);
        var closed = MonthlySettlement.closeMonth(GameMonthly.advance(state, 1, Map.of("1", 100L), null));
        var saved = mapper.readValue(mapper.writeValueAsString(closed), GameProgress.class);
        var report = MonthlySettlement.pending(saved);
        assertThat(report.partial()).isTrue();
        assertThat(report.totalChange()).isZero();
        var ack = MonthlySettlement.acknowledge(saved, report.id());
        assertThat(MonthlySettlement.pending(mapper.readValue(mapper.writeValueAsString(ack), GameProgress.class))).isNull();
    }

    @Test
    void reportUsesActualSkippedMonthAndStaleAcknowledgementCannotDismissNextReport() {
        var state = MonthlySettlement.initialize(state(1000));
        state = MonthlySettlement.closeMonth(GameMonthly.advance(state, 1, Map.of("1", 100L), null));
        String firstId = MonthlySettlement.pending(state).id();
        state = MonthlySettlement.acknowledge(state, firstId);
        var next = GameMonthly.advance(state, 2, Map.of("1", 100L), null);
        next = new GameProgress(next.schemaVersion(), 4, next.totalMonths(), next.initialCash(), next.cash(), next.status(),
                next.assets(), next.positions(), next.histories(), next.trades(), next.performanceHistory(),
                next.marketEvent(), next.eventHistory(), next.pendingAugments(), next.activeAugments(),
                next.newsTriggerCount(), next.eventChain(), 0, null, next.settlementBook());
        var closed = MonthlySettlement.closeMonth(next);
        var report = MonthlySettlement.pending(MonthlySettlement.acknowledge(closed, firstId));
        assertThat(report.fromMonth()).isEqualTo(2);
        assertThat(report.toMonth()).isEqualTo(4);
    }

    private static GameProgress withCash(GameProgress s, long cash) {
        return new GameProgress(s.schemaVersion(), s.currentMonth(), s.totalMonths(), s.initialCash(), cash, s.status(),
                s.assets(), s.positions(), s.histories(), s.trades(), s.performanceHistory(), s.marketEvent(), s.eventHistory(),
                s.pendingAugments(), s.activeAugments(), s.newsTriggerCount(), s.eventChain(), s.dantaUsesMonth(), s.dantaSession(), s.settlementBook());
    }

    private static GameProgress state(long cash) {
        return new GameProgress(1, 1, 12, cash, cash, GameStatus.PLAYING,
                List.of(new GameProgress.Asset("1", "TEST", "테스트", "기술", 100, BigDecimal.ZERO)),
                Map.of(), Map.of("1", List.of(new GameProgress.PricePoint(1, 100))), List.of());
    }
}
