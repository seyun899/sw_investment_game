package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;

public record ActiveAugment(
        String id,
        String title,
        String description,
        AugmentOption.EffectType effectType,
        String targetCategory,
        BigDecimal value,
        int remainingMonths,
        MarketEventCatalog.EventDefinition normalEvent) {

    public ActiveAugment {
        value = value == null ? BigDecimal.ZERO : value;
        remainingMonths = Math.max(0, remainingMonths);
    }

    public ActiveAugment(String id, String title, String description, AugmentOption.EffectType effectType,
            String targetCategory, BigDecimal value, int remainingMonths) {
        this(id, title, description, effectType, targetCategory, value, remainingMonths, null);
    }

    public ActiveAugment decrementMonth() {
        return new ActiveAugment(
                id,
                title,
                description,
                effectType,
                targetCategory,
                value,
                Math.max(0, remainingMonths - 1),
                normalEvent);
    }

    @JsonIgnore
    public boolean isExpired() {
        return remainingMonths <= 0;
    }
}
