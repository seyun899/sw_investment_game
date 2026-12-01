package com.sw.investmentgame.game.api;

import java.util.List;
import com.sw.investmentgame.game.domain.EventChainProgress;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.NewsCatalog;
import com.sw.investmentgame.game.domain.SpecialEventCatalog;

/** Spoiler-safe read model. Internal weights, hidden titles and effects never leave the server. */
public record EventChainResponse(List<NewsView> news, List<ChainView> chains,
        List<EventChainProgress.SurpriseOccurrence> surpriseHistory,
        EventChainProgress.Transition lastTransition) {

    public static EventChainResponse from(GameProgress progress) {
        var facts = progress.eventChain();
        var news = NewsCatalog.all().stream().map(item -> {
            Integer month = facts.discoveredNews().get(item.id());
            return new NewsView(item.id(), month == null ? null : item.title(),
                    month == null ? null : item.description(), month);
        }).toList();
        var chains = SpecialEventCatalog.all().stream().map(event -> {
            var occurred = facts.specialEventHistory().stream().filter(item -> item.eventId().equals(event.id()))
                    .findFirst().orElse(null);
            int found = (int) event.requiredNewsIds().stream().filter(facts.discoveredNews()::containsKey).count();
            return new ChainView(event.id(), event.requiredNewsIds(), found,
                    occurred == null ? null : event.title(), occurred == null ? null : event.description(), occurred);
        }).toList();
        return new EventChainResponse(news, chains, facts.surpriseHistory(), facts.lastTransition());
    }

    public record NewsView(String id, String title, String description, Integer discoveredMonth) {}
    public record ChainView(String id, List<String> requiredNewsIds, int discoveredCount,
            String title, String description, EventChainProgress.SpecialOccurrence occurrence) {}
}
