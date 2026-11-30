package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;

public record AugmentOption(
        String id,
        String title,
        String description,
        EffectType effectType,
        String targetCategory,
        BigDecimal value,
        int durationMonths,
        MarketEventCatalog.EventDefinition normalEvent) {

    public enum EffectType {
        CATEGORY_RATE_BONUS, 
        CASH_BONUS,          
        ALL_RATE_BONUS,
        NORMAL_EVENT
    }

    public AugmentOption {
        value = value == null ? BigDecimal.ZERO : value;
        durationMonths = Math.max(0, durationMonths);
    }

    public AugmentOption(String id, String title, String description, EffectType effectType,
            String targetCategory, BigDecimal value, int durationMonths) {
        this(id, title, description, effectType, targetCategory, value, durationMonths, null);
    }

    public static AugmentOption fromNormalEvent(MarketEventCatalog.EventDefinition event) {
        return new AugmentOption(event.id(), event.title(), event.description(), EffectType.NORMAL_EVENT,
                null, BigDecimal.ZERO, ExpandedEventCatalog.duration(event.id()), event);
    }

    public ActiveAugment toActive() {
        return new ActiveAugment(
                id,
                title,
                description,
                effectType,
                targetCategory,
                value,
                durationMonths,
                normalEvent);
    }
}
