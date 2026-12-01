package com.sw.investmentgame.game.domain;

public class TradeException extends RuntimeException {

    public enum Reason {
        INVALID_TRADE, ASSET_NOT_FOUND, INSUFFICIENT_CASH, INSUFFICIENT_HOLDINGS,
        GAME_FINISHED, AUGMENT_REQUIRED, INVALID_TRADE_AMOUNT, INVALID_GAME_STATE
    }

    private final Reason reason;

    public TradeException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
