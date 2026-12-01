package com.sw.investmentgame.game.domain;

public class MonthException extends RuntimeException {
    public enum Reason {
        INVALID_MONTH, INVALID_AUGMENT, AUGMENT_REQUIRED, MONTH_MISMATCH, GAME_FINISHED, INVALID_GAME_STATE,
        MARKET_ENGINE_UNAVAILABLE, INVALID_MARKET_RESPONSE
    }

    private final Reason reason;

    public MonthException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
