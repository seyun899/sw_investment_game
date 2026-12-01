package com.sw.investmentgame.game.application;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.MarketEventCatalog;
import com.sw.investmentgame.game.domain.QuestCondition;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.persistence.QuestPersistence;

// 퀘스트 정의를 가져오고, 달성 여부를 검사하며, 게임별 퀘스트 상태를 갱신한다.
@Service
@Profile("db")
public class QuestService {

    private final QuestPersistence persistence;
    private final QuestConditionFactory conditionFactory;

    public QuestService(
            QuestPersistence persistence,
            QuestConditionFactory conditionFactory) {
        this.persistence = persistence;
        this.conditionFactory = conditionFactory;
    }

    public List<QuestProgress> initialize() {

        Set<String> validEventIds = java.util.stream.Stream.concat(MarketEventCatalog.all().stream(),
                com.sw.investmentgame.game.domain.QuestEventCatalog.all().stream())
                .map(MarketEventCatalog.EventDefinition::id)
                .collect(Collectors.toSet());

        List<QuestProgress> quests = persistence.findAll().stream()
                .map(QuestProgress::from)
                .toList();

        for (QuestProgress quest : quests) {
            List<String> invalidEventIds = quest.rewardEventIds().stream()
                    .filter(eventId -> !validEventIds.contains(eventId))
                    .toList();

            if (!invalidEventIds.isEmpty()) {
                throw new IllegalStateException(
                        "존재하지 않는 시장 이벤트 ID입니다. questId="
                                + quest.questId()
                                + ", eventIds="
                                + invalidEventIds
                );
            }
        }

        return quests;
    }

    public GameProgress evaluate(GameProgress progress) {

        var definitions = progress.quests().isEmpty() ? initialize() : progress.quests();
        var facts = progress.eventChain().completedQuestIds();
        List<QuestProgress> quests = definitions.stream()
                .map(quest -> {

                    // 이미 완료된 퀘스트는 다시 검사하지 않음
                    if (facts.contains(com.sw.investmentgame.game.domain.QuestEventCatalog.PRIMARY_CAPITAL_QUEST)
                            && quest.questId() == 1) return quest.complete();
                    if (quest.completed() || progress.dantaSession() != null) {
                        return quest;
                    }

                    // 퀘스트 정의를 실제 조건 객체로 변환
                    QuestCondition condition =
                            conditionFactory.create(quest);

                    // 조건 충족 여부에 따라 완료 상태 변경
                    return condition.isSatisfied(progress)
                            ? quest.complete()
                            : quest;
                })
                .toList();

        var rewards = quests.stream().filter(QuestProgress::completed).flatMap(q -> q.rewardEventIds().stream()).collect(Collectors.toSet());
        if (progress.quests().equals(quests) && facts.containsAll(rewards)) return progress;
        var updated = progress.withQuests(quests);
        return updated.withTurnState(updated.cash(), updated.pendingAugments(), updated.activeAugments(),
                updated.eventChain().withCompletedQuests(rewards));
    }
}
