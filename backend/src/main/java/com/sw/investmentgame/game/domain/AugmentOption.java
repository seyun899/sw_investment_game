package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;

public record AugmentOption(
        String id,
        String title,
        String description,
        EffectType effectType,
        String targetCategory,
        BigDecimal value,
        int durationMonths) {

    public enum EffectType {
        CATEGORY_RATE_BONUS, 
        CASH_BONUS,          
        ALL_RATE_BONUS       
    }

    public AugmentOption {
        value = value == null ? BigDecimal.ZERO : value;
        durationMonths = Math.max(0, durationMonths);
    }

    public ActiveAugment toActive() {
        return new ActiveAugment(
                id,
                title,
                description,
                effectType,
                targetCategory,
                value,
                durationMonths);
    }
}