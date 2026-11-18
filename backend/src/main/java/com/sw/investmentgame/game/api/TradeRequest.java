package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.domain.TradeException;

public record TradeRequest(String assetId, String side, JsonNode quantity) {

    public int validatedQuantity() {
        // Reject strings and fractions instead of Jackson's default integer coercion.
        if (quantity == null || !quantity.isIntegralNumber() || !quantity.canConvertToInt() || quantity.intValue() <= 0) {
            throw new TradeException(TradeException.Reason.INVALID_TRADE, "거래 수량은 양의 INT 정수로 입력해 주세요.");
        }
        return quantity.intValue();
    }
}
