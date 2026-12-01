package com.sw.investmentgame.game.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sw.investmentgame.game.domain.QuestCondition;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.domain.condition.AssetValueCondition;

class QuestConditionFactoryTest {

    private final QuestConditionFactory factory = new QuestConditionFactory();

    @Test
    @DisplayName("ASSET_VALUE 조건이면 AssetValueCondition을 생성한다")
    void createsAssetValueCondition() {
        QuestProgress quest = new QuestProgress(
                1,
                "첫 투자",
                "첫 투자를 진행한다",
                "ASSET_VALUE",
                10_000_000L,
                List.of("alien-visit"),
                false
        );

        QuestCondition condition = factory.create(quest);

        assertThat(condition)
                .isInstanceOf(AssetValueCondition.class);

        assertThat(((AssetValueCondition) condition).targetValue())
                .isEqualTo(10_000_000L);
    }

    @Test
    @DisplayName("지원하지 않는 조건 유형이면 예외가 발생한다")
    void rejectsUnsupportedConditionType() {
        QuestProgress quest = new QuestProgress(
                1,
                "잘못된 퀘스트",
                "지원하지 않는 조건",
                "UNKNOWN",
                10_000_000L,
                List.of(),
                false
        );

        assertThatThrownBy(() -> factory.create(quest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UNKNOWN");
    }
}