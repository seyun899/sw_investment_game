package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

// 특정 게임에서 퀘스트가 어떤 상태인지 저장한다.
public record QuestProgress(
    int questId,
    String name,
    String description,
    String conditionType,
    JsonNode conditionData,
    List<Integer> rewardEventIds,
    boolean completed
) {
    public QuestProgress {
        conditionData = conditionData == null
                ? null
                : conditionData.deepCopy();

        rewardEventIds = rewardEventIds == null
                ? List.of()
                : List.copyOf(rewardEventIds);
    }

    public static QuestProgress from(QuestDefinition definition) {
        return new QuestProgress(
                definition.id(),
                definition.name(),
                definition.description(),
                definition.conditionType(),
                definition.conditionData(),
                definition.rewardEventIds(),
                false
        );
    }

    public QuestProgress complete() {
        return new QuestProgress(
                questId,
                name,
                description,
                conditionType,
                conditionData,
                rewardEventIds,
                true
        );
    }
}
