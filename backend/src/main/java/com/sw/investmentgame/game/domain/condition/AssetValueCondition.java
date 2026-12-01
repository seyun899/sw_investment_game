package com.sw.investmentgame.game.domain.condition;

import java.math.BigDecimal;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.Portfolio;
import com.sw.investmentgame.game.domain.QuestCondition;


public record AssetValueCondition(
    // DB에 저장된 목표치 데이터
    long targetValue
) implements QuestCondition {

    @Override
    public boolean isSatisfied(GameProgress progress) {
        // Portfolio 총자산 필드값 가져오기
        BigDecimal currentAssets = Portfolio.evaluate(progress).totalAssets();

        // 총자산 필드값과 목표치를 비교
        return currentAssets.compareTo(BigDecimal.valueOf(targetValue)) >= 0;
    }
}
