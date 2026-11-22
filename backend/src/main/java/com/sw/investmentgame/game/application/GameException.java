package com.sw.investmentgame.game.application;

public class GameException extends RuntimeException {

    public enum Reason {
        GAME_NOT_FOUND,
        ASSET_CATALOG_UNAVAILABLE,
        GAME_STATE_INVALID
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
