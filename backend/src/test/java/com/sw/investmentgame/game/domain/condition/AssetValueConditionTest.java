package com.sw.investmentgame.game.domain.condition;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameStatus;

class AssetValueConditionTest {

    @Test
    @DisplayName("총자산이 목표 금액과 같으면 조건을 만족한다")
    void satisfiesWhenAssetsEqualTarget() {
        AssetValueCondition condition = new AssetValueCondition(10_000_000L);
        GameProgress progress = createProgress(10_000_000L);

        assertThat(condition.isSatisfied(progress)).isTrue();
    }

    @Test
    @DisplayName("총자산이 목표 금액보다 크면 조건을 만족한다")
    void satisfiesWhenAssetsExceedTarget() {
        AssetValueCondition condition = new AssetValueCondition(10_000_000L);
        GameProgress progress = createProgress(12_000_000L);

        assertThat(condition.isSatisfied(progress)).isTrue();
    }

    @Test
    @DisplayName("총자산이 목표 금액보다 작으면 조건을 만족하지 않는다")
    void doesNotSatisfyWhenAssetsBelowTarget() {
        AssetValueCondition condition = new AssetValueCondition(10_000_000L);
        GameProgress progress = createProgress(9_000_000L);

        assertThat(condition.isSatisfied(progress)).isFalse();
    }

    private GameProgress createProgress(long cash) {
        return new GameProgress(
                GameProgress.SCHEMA_VERSION,
                1,
                GameProgress.TOTAL_MONTHS,
                10_000_000L,
                cash,
                GameStatus.PLAYING,
                List.of(),
                Map.of(),
                Map.of(),
                List.of()
        );
    }
}