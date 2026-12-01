package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.domain.TradeException;

public record DantaTradeRequest(String side, JsonNode price) {
    public long validatedPrice() {
        if (price == null || !price.isIntegralNumber() || !price.canConvertToLong() || price.longValue() <= 0)
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "거래 가격은 양의 정수여야 합니다.");
        return price.longValue();
    }
}
