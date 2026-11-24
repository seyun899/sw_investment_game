package com.sw.investmentgame.game.application;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.sw.investmentgame.game.domain.GameProgress;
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
        return persistence.findAll().stream()
                .map(QuestProgress::from)
                .toList();
    }

    public GameProgress evaluate(GameProgress progress) {

        List<QuestProgress> quests = progress.quests().stream()
                .map(quest -> {

                    // 이미 완료된 퀘스트는 다시 검사하지 않음
                    if (quest.completed()) {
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

        return progress.withQuests(quests);
    }
}
