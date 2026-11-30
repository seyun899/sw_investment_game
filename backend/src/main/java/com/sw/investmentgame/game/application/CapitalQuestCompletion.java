package com.sw.investmentgame.game.application;

import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.QuestEventCatalog;
import com.sw.investmentgame.game.domain.condition.AssetValueCondition;

@Component
final class CapitalQuestCompletion implements QuestCompletionSource {
    private static final AssetValueCondition GOAL = new AssetValueCondition(20_000_000L);

    @Override
    public Set<String> completedQuestIds(UUID gameId, GameProgress progress) {
        return GOAL.isSatisfied(progress) ? Set.of(QuestEventCatalog.PRIMARY_CAPITAL_QUEST) : Set.of();
    }
}
