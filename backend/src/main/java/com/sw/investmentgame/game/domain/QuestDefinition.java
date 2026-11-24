package com.sw.investmentgame.game.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

// DB에 저장된 퀘스트의 기본 정보를 표현한다.
public record QuestDefinition(
    int id,
    String name,
    String description,
    String conditionType,
    JsonNode conditionData,
    List<Integer> rewardEventIds
) {
    public QuestDefinition {
        conditionData = conditionData == null
                ? null
                : conditionData.deepCopy();

        rewardEventIds = rewardEventIds == null
                ? List.of()
                : List.copyOf(rewardEventIds);
    }
}
