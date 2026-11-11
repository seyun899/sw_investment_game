package com.sw.investmentgame.game.domain;

import java.util.Iterator;
import java.util.List;
import java.util.PrimitiveIterator;
import java.util.UUID;
import java.util.stream.LongStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class GameFactoryTest {

    private static final UUID GAME_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");

    @Test
    @DisplayName("신규 게임은 1월, 현금 1천만 원, 진행 중 상태와 빈 닉네임으로 시작한다")
    void createsInitialGameState() {
        Game game = new GameFactory(() -> GAME_ID, () -> 42L).create();

        assertThat(game.getId()).isEqualTo(GAME_ID);
        assertThat(game.getSeed()).isEqualTo(42L);
        assertThat(game.getCash()).isEqualTo(10_000_000L);
        assertThat(game.getCurrentMonth()).isEqualTo(1);
        assertThat(game.getStatus()).isEqualTo(GameStatus.PLAYING);
        assertThat(game.getPlayerName()).isNull();
    }

    @ParameterizedTest(name = "시드 {0}을 손실 없이 유지한다")
    @ValueSource(longs = {Long.MIN_VALUE, -1L, 0L, Long.MAX_VALUE})
    void preservesFullLongSeed(long seed) {
        Game game = new GameFactory(() -> GAME_ID, () -> seed).create();

        assertThat(game.getSeed()).isEqualTo(seed);
    }

    @Test
    @DisplayName("게임을 만들 때마다 새로운 UUID와 시드를 생성하고 이전 게임 상태를 유지한다")
    void generatesIdentityAndSeedForEachGame() {
        UUID secondId = UUID.fromString("00000000-0000-4000-8000-000000000002");
        Iterator<UUID> ids = List.of(GAME_ID, secondId).iterator();
        PrimitiveIterator.OfLong seeds = LongStream.of(Long.MIN_VALUE, Long.MAX_VALUE).iterator();
        GameFactory factory = new GameFactory(ids::next, seeds::nextLong);

        Game first = factory.create();
        Game second = factory.create();

        assertThat(first).isNotSameAs(second);
        assertThat(first.getId()).isEqualTo(GAME_ID);
        assertThat(first.getSeed()).isEqualTo(Long.MIN_VALUE);
        assertThat(second.getId()).isEqualTo(secondId);
        assertThat(second.getSeed()).isEqualTo(Long.MAX_VALUE);
        assertThat(first.getCash()).isEqualTo(10_000_000L);
        assertThat(second.getCash()).isEqualTo(10_000_000L);
        assertThat(ids.hasNext()).isFalse();
        assertThat(seeds.hasNext()).isFalse();
    }

    @Test
    @DisplayName("기본 생성기는 랜덤 UUID를 가진 게임을 생성한다")
    void createsGameUsingDefaultGenerators() {
        Game game = new GameFactory().create();

        assertThat(game.getId()).isNotNull();
        assertThat(game.getId().version()).isEqualTo(4);
        assertThat(game.getId().variant()).isEqualTo(2);
    }

    @Test
    @DisplayName("UUID가 없는 게임은 생성할 수 없다")
    void rejectsMissingGameId() {
        GameFactory factory = new GameFactory(() -> null, () -> 42L);

        assertThatNullPointerException().isThrownBy(factory::create);
    }
}
