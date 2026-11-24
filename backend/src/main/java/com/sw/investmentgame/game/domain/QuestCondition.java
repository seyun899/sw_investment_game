package com.sw.investmentgame.game.domain;

// 모든 퀘스트 조건이 공통적으로 구현해야 하는 규칙을 정의한다.
public interface QuestCondition {

    boolean isSatisfied(GameProgress progress);

}
