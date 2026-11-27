package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Persistent facts only. Chain progress and public catalogues are derived from these facts. */
public record EventChainProgress(
        Map<String, Integer> discoveredNews,
        List<SpecialOccurrence> specialEventHistory,
        List<SurpriseOccurrence> surpriseHistory,
        Transition lastTransition) {
    public EventChainProgress {
        discoveredNews = discoveredNews == null ? Map.of() : Map.copyOf(discoveredNews);
        specialEventHistory = specialEventHistory == null ? List.of() : List.copyOf(specialEventHistory);
        surpriseHistory = surpriseHistory == null ? List.of() : List.copyOf(surpriseHistory);
    }

    public static EventChainProgress empty() {
        return new EventChainProgress(Map.of(), List.of(), List.of(), null);
    }

    public record PriceChange(String assetId, long before, long after) {}

    public record SpecialOccurrence(String eventId, int month, List<String> newsIds,
            List<GameProgress.EventEffect> effects, long cashDelta, int extraMonthsSkipped,
            List<PriceChange> priceChanges) {
        public SpecialOccurrence {
            newsIds = List.copyOf(newsIds);
            effects = List.copyOf(effects);
            priceChanges = List.copyOf(priceChanges);
        }
    }

    public record SurpriseOccurrence(String eventId, int month, String title, String description,
            String targetCategory, BigDecimal rateDelta, long cashDelta) {}

    public record Transition(int fromMonth, int toMonth, int extraMonthsSkipped) {}
}
