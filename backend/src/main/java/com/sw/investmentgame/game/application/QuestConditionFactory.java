package com.sw.investmentgame.game.application;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.sw.investmentgame.game.domain.QuestCondition;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.domain.condition.*;

// 퀘스트 정의를 읽고 적절한 조건 구현 객체를 생성한다.
@Component
public class QuestConditionFactory {

    private final ObjectMapper objectMapper;

    public QuestConditionFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public QuestCondition create(QuestProgress quest) {

        try {
            return switch (quest.conditionType()) {

                case "ASSET_VALUE" -> {
                    AssetValueParameters params =
                            objectMapper.treeToValue(
                                    quest.conditionData(),
                                    AssetValueParameters.class
                            );

                    yield new AssetValueCondition(params.targetValue());
                }

                default -> throw new IllegalArgumentException(
                        "지원하지 않는 퀘스트 조건입니다: "
                                + quest.conditionType()
                );
            };

        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(
                    "퀘스트 조건 데이터가 올바르지 않습니다.", e
            );
        }
    }

    private record AssetValueParameters(long targetValue) {
    }
}
