package com.sw.investmentgame.game.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class GameMonthlyTest {
    @Test
    void advancesAllPricesAndHistoryWithoutChangingCashOrHoldings() {
        var initial = initial();
        var bought = GameTrading.execute(initial, "1", "buy", 2);
        var next = GameMonthly.advance(bought, 1, Map.of("1", 11000L, "2", 19500L));
        assertThat(next.currentMonth()).isEqualTo(2);
        assertThat(next.cash()).isEqualTo(bought.cash());
        assertThat(next.positions()).isEqualTo(bought.positions());
        assertThat(next.trades()).isEqualTo(bought.trades());
        assertThat(next.assets().getFirst().changeRate()).isEqualByComparingTo("10");
        assertThat(next.assets().getLast().changeRate()).isEqualByComparingTo("-2.5");
        assertThat(next.histories().get("1")).containsExactly(new GameProgress.PricePoint(1, 10000), new GameProgress.PricePoint(2, 11000));
        assertThat(initial.histories().get("1")).hasSize(1);
        assertThat(initial.currentMonth()).isEqualTo(1);
    }

    // 수정 - 김세훈
    @Test
    void preservesQuestProgressAfterMonthlyAdvance() {
        var quests = List.of(
                new QuestProgress(
                        1, "첫 투자", "첫 투자 진행",
                        "ASSET_VALUE", 10_000_000L,
                        List.of("alien-visit"), false
                ),
                new QuestProgress(
                        2, "자산 달성", "목표 자산 달성",
                        "ASSET_VALUE", 20_000_000L,
                        List.of("general-ai"), true
                )
        );

        var original = initial().withQuests(quests);

        var next = GameMonthly.advance(
                original, 1, Map.of("1", 11000L, "2", 19500L)
        );

        assertThat(next.quests()).containsExactlyElementsOf(quests);
        assertThat(next.quests().get(0).completed()).isFalse();
        assertThat(next.quests().get(1).completed()).isTrue();
    }

    @Test
    void permitsExactlyElevenAdvancesAndFinishesInDecember() {
        var state = initial();
        for (int month = 1; month <= 11; month++) {
            state = GameMonthly.advance(state, month, Map.of("1", 10000L, "2", 20000L));
        }
        assertThat(state.currentMonth()).isEqualTo(12);
        assertThat(state.status()).isEqualTo(GameStatus.FINISHED);
        assertThat(state.histories().get("1")).hasSize(12);
        final var finished = state;
        assertThatThrownBy(() -> GameMonthly.advance(finished, 12, Map.of("1", 10000L, "2", 20000L)))
                .isInstanceOfSatisfying(MonthException.class, error -> assertThat(error.getReason()).isEqualTo(MonthException.Reason.GAME_FINISHED));
        assertThatThrownBy(() -> GameTrading.execute(finished, "1", "buy", 1)).isInstanceOf(TradeException.class);
    }

    @Test
    void rejectsStaleMonthAndPartialOrInvalidPrices() {
        var state = initial();
        assertThatThrownBy(() -> GameMonthly.advance(state, 2, Map.of("1", 10000L, "2", 20000L)))
                .isInstanceOfSatisfying(MonthException.class, error -> assertThat(error.getReason()).isEqualTo(MonthException.Reason.MONTH_MISMATCH));
        for (var prices : List.of(Map.of("1", 10000L), Map.of("1", 0L, "2", 20000L), Map.of("1", 10000L, "2", 20000L, "3", 100L))) {
            assertThatThrownBy(() -> GameMonthly.advance(state, 1, prices)).isInstanceOf(MonthException.class);
        }
        assertThat(state.currentMonth()).isEqualTo(1);
    }

    @Test
    void preservesSnapshotRangesAndReadsOldJsonWithoutRanges() throws Exception {
        var original = GameProgress.start(new GameFactory(UUID::randomUUID, () -> 1L).create(),
        List.of(new AssetCatalogItem(1, "A", "종목A", "기술", 10000,
                new java.math.BigDecimal("-5"), new java.math.BigDecimal("8"))),
        List.of());
        assertThat(original.assets().getFirst().minChangeRate()).isEqualByComparingTo("-5");
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.databind.node.ObjectNode tree = mapper.valueToTree(original);
        var asset = (com.fasterxml.jackson.databind.node.ObjectNode) tree.get("assets").get(0);
        asset.remove("minChangeRate");
        asset.remove("maxChangeRate");
        var restored = mapper.treeToValue(tree, GameProgress.class);
        assertThat(restored.assets().getFirst().minChangeRate()).isZero();
        assertThat(restored.assets().getFirst().maxChangeRate()).isZero();
    }

    private static GameProgress initial() {
        return GameProgress.start(new GameFactory(UUID::randomUUID, () -> 1L).create(),
                List.of(new AssetCatalogItem(1, "A", "종목A", "기술", 10000),
                        new AssetCatalogItem(2, "B", "종목B", "ETF", 20000)),
                List.of());
    }
}
