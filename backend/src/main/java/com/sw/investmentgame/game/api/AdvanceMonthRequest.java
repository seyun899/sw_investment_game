package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.domain.MonthException;

public record AdvanceMonthRequest(JsonNode currentMonth, String selectedAugmentId) {

    public AdvanceMonthRequest(JsonNode currentMonth) {
        this(currentMonth, null);
    }

    public int validatedMonth() {
        if (currentMonth == null || !currentMonth.isIntegralNumber() || !currentMonth.canConvertToInt()
                || currentMonth.intValue() < 1 || currentMonth.intValue() > 12) {
            throw new MonthException(MonthException.Reason.INVALID_MONTH, "현재 월은 1~12 사이의 JSON 정수여야 합니다.");
        }
        return currentMonth.intValue();
    }
}