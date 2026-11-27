package com.sw.investmentgame.game.domain;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties("expired")
public record ActiveAugment(
        String id,
        String title,
        String description,
        AugmentOption.EffectType effectType,
        String targetCategory,
        BigDecimal value,
        int remainingMonths) {

    public ActiveAugment {
        value = value == null ? BigDecimal.ZERO : value;
        remainingMonths = Math.max(0, remainingMonths);
    }

    public ActiveAugment decrementMonth() {
        return new ActiveAugment(
                id,
                title,
                description,
                effectType,
                targetCategory,
                value,
                Math.max(0, remainingMonths - 1));
    }

    public boolean isExpired() {
        return remainingMonths <= 0;
    }
}
