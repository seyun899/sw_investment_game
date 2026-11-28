package com.sw.investmentgame.game.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameProgress.MarketEvent;
import com.sw.investmentgame.game.domain.GameStatus;
import com.sw.investmentgame.game.domain.QuestCondition;
import com.sw.investmentgame.game.domain.QuestDefinition;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.persistence.QuestPersistence;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestServiceTest {

    @Mock
    private QuestPersistence persistence;

    @Mock
    private QuestConditionFactory conditionFactory;

    private QuestService questService;

    @BeforeEach
    void setUp() {
        questService = new QuestService(persistence, conditionFactory);
    }

    @Test
    @DisplayName("존재하는 시장 이벤트 ID를 가진 퀘스트는 정상적으로 초기화한다")
    void initializesQuestWithValidEventId() {
        QuestDefinition definition = new QuestDefinition(
                1,
                "첫 투자",
                "첫 투자를 진행한다",
                "ASSET_VALUE",
                10_000_000L,
                List.of("alien-visit")
        );

        when(persistence.findAll()).thenReturn(List.of(definition));

        List<QuestProgress> quests = questService.initialize();

        assertThat(quests).hasSize(1);
        assertThat(quests.get(0).rewardEventIds())
                .containsExactly("alien-visit");
    }

    @Test
    @DisplayName("존재하지 않는 시장 이벤트 ID가 있으면 초기화에 실패한다")
    void rejectsInvalidEventId() {
        QuestDefinition definition = new QuestDefinition(
                1,
                "잘못된 퀘스트",
                "잘못된 이벤트 ID를 가진 퀘스트",
                "ASSET_VALUE",
                10_000_000L,
                List.of("not-existing-event")
        );

        when(persistence.findAll()).thenReturn(List.of(definition));

        assertThatThrownBy(() -> questService.initialize())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("questId=1")
                .hasMessageContaining("not-existing-event");
    }

    @Test
    @DisplayName("퀘스트 조건을 만족하면 완료 상태로 변경한다")
    void completesQuestWhenConditionIsSatisfied() {
        QuestProgress quest = new QuestProgress(
                1,
                "첫 투자",
                "첫 투자를 진행한다",
                "ASSET_VALUE",
                10_000_000L,
                List.of("alien-visit"),
                false
        );

        GameProgress progress = createProgress(List.of(quest));

        QuestCondition condition = mock(QuestCondition.class);
        when(conditionFactory.create(quest)).thenReturn(condition);
        when(condition.isSatisfied(progress)).thenReturn(true);

        GameProgress result = questService.evaluate(progress);

        assertThat(result.quests()).hasSize(1);
        assertThat(result.quests().get(0).completed()).isTrue();
        assertThat(result.quests().get(0).rewardEventIds())
                .containsExactly("alien-visit");

        verify(condition).isSatisfied(progress);
    }

    @Test
    @DisplayName("이미 완료된 퀘스트는 다시 평가하지 않고 보상 이벤트 ID를 유지한다")
    void doesNotEvaluateAlreadyCompletedQuest() {
        QuestProgress quest = new QuestProgress(
                1,
                "첫 투자",
                "첫 투자를 진행한다",
                "ASSET_VALUE",
                10_000_000L,
                List.of("alien-visit"),
                true
        );

        GameProgress progress = createProgress(List.of(quest));

        GameProgress result = questService.evaluate(progress);

        assertThat(result.quests()).containsExactly(quest);
        assertThat(result.quests().getFirst().completed()).isTrue();
        assertThat(result.quests().getFirst().rewardEventIds())
                .containsExactly("alien-visit");

        verifyNoInteractions(conditionFactory);
    }

    private GameProgress createProgress(List<QuestProgress> quests) {
        return new GameProgress(
                GameProgress.SCHEMA_VERSION,
                1,
                GameProgress.TOTAL_MONTHS,
                10_000_000L,
                10_000_000L,
                GameStatus.PLAYING,
                List.of(),
                Map.of(),
                Map.of(),
                List.of(),
                List.of(),
                MarketEvent.initial(),
                List.of(),
                quests
        );
    }
}