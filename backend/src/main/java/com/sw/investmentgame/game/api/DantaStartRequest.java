package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.domain.TradeException;

public record DantaStartRequest(String assetId, JsonNode budget, JsonNode quantity) {
    public long validatedBudget() {
        if (budget == null || !budget.isIntegralNumber() || !budget.canConvertToLong() || budget.longValue() <= 0)
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "시작 자금은 양의 정수여야 합니다.");
        return budget.longValue();
    }
    public int validatedQuantity() {
        if (quantity == null || !quantity.isIntegralNumber() || !quantity.canConvertToInt() || quantity.intValue() <= 0)
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "1회 거래 수량은 양의 정수여야 합니다.");
        return quantity.intValue();
    }
}
