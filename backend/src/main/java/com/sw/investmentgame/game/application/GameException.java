package com.sw.investmentgame.game.application;

public class GameException extends RuntimeException {

    public enum Reason {
        GAME_NOT_FOUND,
        GAME_ACCESS_DENIED,
        ASSET_CATALOG_UNAVAILABLE,
        GAME_STATE_INVALID,
        INVALID_NICKNAME,
        GAME_NOT_FINISHED,
        RESULT_ALREADY_SUBMITTED,
        RESULT_OUT_OF_RANGE,
        SETTLEMENT_PENDING,
        SETTLEMENT_NOT_FOUND
    }

    private final Reason reason;

    public GameException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
