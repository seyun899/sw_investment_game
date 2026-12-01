package com.sw.investmentgame.game.application;

import java.util.Set;
import java.util.UUID;
import com.sw.investmentgame.game.domain.GameProgress;

/**
 * Optional Spring bean implemented by the quest feature. Return only server-verified completion IDs.
 * Called under the game's write lock before settlement; implementations must be read-only.
 * No bean means no new completions, so a missing quest feature keeps quest events locked.
 */
@FunctionalInterface
public interface QuestCompletionSource {
    Set<String> completedQuestIds(UUID gameId, GameProgress progress);
}
