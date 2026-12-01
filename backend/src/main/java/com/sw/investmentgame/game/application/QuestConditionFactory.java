package com.sw.investmentgame.game.application;

import org.springframework.stereotype.Component;

import com.sw.investmentgame.game.domain.QuestCondition;
import com.sw.investmentgame.game.domain.QuestProgress;
import com.sw.investmentgame.game.domain.condition.*;

// 퀘스트 정의를 읽고 적절한 조건 구현 객체를 생성한다.
@Component
public class QuestConditionFactory {

    public QuestCondition create(QuestProgress quest) {

        return switch (quest.conditionType()) {

            case "ASSET_VALUE" ->
                    new AssetValueCondition(quest.targetValue());

            default ->
                    throw new IllegalArgumentException(
                            "지원하지 않는 퀘스트 조건입니다: "
                                    + quest.conditionType()
                    );
        };
    }
}
