package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.sw.investmentgame.game.domain.TradeException.Reason.*;
import static org.assertj.core.api.Assertions.*;

class GameTradingTest {

    @Test
    void buysAtServerPriceAndKeepsOriginalStateUnchanged() {
        var original = state(10_000_000, 10_000, Map.of(), GameStatus.PLAYING);
        var next = GameTrading.execute(original, "1", "buy", 2);
        assertThat(next.cash()).isEqualTo(9_980_000);
        assertThat(next.positions().get("1").quantity()).isEqualTo(2);
        assertThat(next.positions().get("1").averagePrice()).isEqualByComparingTo("10000");
        assertThat(next.trades()).singleElement().satisfies(trade -> {
            assertThat(trade.totalAmount()).isEqualTo(20000);
            assertThat(trade.price()).isEqualTo(10000);
            assertThat(trade.month()).isEqualTo(1);
            assertThat(java.util.UUID.fromString(trade.id())).isNotNull();
        });
        assertThat(next.histories()).isEqualTo(original.histories());
        assertThat(original.cash()).isEqualTo(10_000_000);
        assertThat(original.positions()).isEmpty();
        assertThat(original.trades()).isEmpty();
    }

    // 수정 - 김세훈
    @Test
    void preservesQuestProgressAfterTrading() {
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

        var original = state(
                10_000_000, 10_000, Map.of(), GameStatus.PLAYING
        ).withQuests(quests);

        var next = GameTrading.execute(original, "1", "buy", 2);

        assertThat(next.quests()).containsExactlyElementsOf(quests);
        assertThat(next.quests().get(0).completed()).isFalse();
        assertThat(next.quests().get(1).completed()).isTrue();
    }


    @Test
    void calculatesWeightedAverageWithoutRoundingToWon() {
        var position = new GameProgress.Position(2, BigDecimal.valueOf(10000));
        var next = GameTrading.execute(state(1_000_000, 15000, Map.of("1", position), GameStatus.PLAYING), "1", "buy", 1);
        assertThat(next.positions().get("1").averagePrice()).isEqualByComparingTo(
                BigDecimal.valueOf(35000).divide(BigDecimal.valueOf(3), MathContext.DECIMAL128));
        assertThat(next.positions().get("1").quantity()).isEqualTo(3);
    }

    @Test
    void partialSellKeepsAverageAndFullSellRemovesPosition() {
        var position = new GameProgress.Position(3, new BigDecimal("10000.125"));
        var partial = GameTrading.execute(state(9_970_000, 15000, Map.of("1", position), GameStatus.PLAYING), "1", "sell", 1);
        assertThat(partial.cash()).isEqualTo(9_985_000);
        assertThat(partial.positions().get("1").quantity()).isEqualTo(2);
        assertThat(partial.positions().get("1").averagePrice()).isEqualByComparingTo("10000.125");
        var full = GameTrading.execute(partial, "1", "sell", 2);
        assertThat(full.cash()).isEqualTo(10_015_000);
        assertThat(full.positions()).isEmpty();
        assertThat(full.trades()).extracting(GameProgress.Trade::quantity).containsExactly(2, 1);
        assertThat(full.trades()).extracting(GameProgress.Trade::id).doesNotHaveDuplicates();
    }

    @Test
    void refusesInsufficientCashAndHoldings() {
        var original = state(10000, 10000, Map.of(), GameStatus.PLAYING);
        rejects(original, "1", "buy", 2, INSUFFICIENT_CASH);
        rejects(original, "1", "sell", 1, INSUFFICIENT_HOLDINGS);
        assertThat(original.cash()).isEqualTo(10000);
        assertThat(original.trades()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejectsNonPositiveQuantity(int quantity) {
        rejects(state(10000, 10000, Map.of(), GameStatus.PLAYING), "1", "buy", quantity, INVALID_TRADE);
    }

    @Test
    void rejectsMissingAssetsInvalidSideAndFinishedGame() {
        var state = state(10000, 10000, Map.of(), GameStatus.PLAYING);
        rejects(state, "unknown", "buy", 1, ASSET_NOT_FOUND);
        rejects(state, "1", "BUY", 1, INVALID_TRADE);
        rejects(state, null, "buy", 1, INVALID_TRADE);
        rejects(state, "1", null, 1, INVALID_TRADE);
        rejects(state(10000, 10000, Map.of(), GameStatus.FINISHED), "1", "buy", 1, GAME_FINISHED);
    }

    @Test
    void rejectsMoneyAndQuantityOverflow() {
        rejects(state(Long.MAX_VALUE, Long.MAX_VALUE, Map.of(), GameStatus.PLAYING), "1", "buy", 2, INVALID_TRADE_AMOUNT);
        rejects(state(Long.MAX_VALUE, 1, Map.of("1", new GameProgress.Position(1, BigDecimal.ONE)),
                GameStatus.PLAYING), "1", "sell", 1, INVALID_TRADE_AMOUNT);
        rejects(state(100, 1, Map.of("1", new GameProgress.Position(Integer.MAX_VALUE, BigDecimal.ONE)),
                GameStatus.PLAYING), "1", "buy", 1, INVALID_TRADE_AMOUNT);
    }

    @Test
    void rejectsInvalidStoredPriceOrPosition() {
        rejects(state(100, 0, Map.of(), GameStatus.PLAYING), "1", "buy", 1, INVALID_GAME_STATE);
        rejects(state(100, 1, Map.of("1", new GameProgress.Position(0, BigDecimal.ONE)),
                GameStatus.PLAYING), "1", "buy", 1, INVALID_GAME_STATE);
    }

    private static void rejects(GameProgress state, String asset, String side, int quantity, TradeException.Reason reason) {
        assertThatThrownBy(() -> GameTrading.execute(state, asset, side, quantity))
                .isInstanceOfSatisfying(TradeException.class, error -> assertThat(error.getReason()).isEqualTo(reason));
    }

    private static GameProgress state(long cash, long price, Map<String, GameProgress.Position> positions, GameStatus status) {
        return new GameProgress(1, 1, 12, 10_000_000, cash, status,
                List.of(new GameProgress.Asset("1", "TEST", "종목", "기술", price, BigDecimal.ZERO)),
                positions, Map.of("1", List.of(new GameProgress.PricePoint(1, price))), List.of());
    }
}
