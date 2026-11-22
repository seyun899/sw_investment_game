package com.sw.investmentgame.game.domain;

import java.util.Objects;
import java.util.UUID;

public final class Game {

    public static final long INITIAL_CASH = 10_000_000L;
    public static final int INITIAL_MONTH = 1;

    private final UUID id;
    private final long seed;
    private final long cash;
    private final int currentMonth;
    private final GameStatus status;
    private final String playerName;

    Game(UUID id, long seed) {
        this.id = Objects.requireNonNull(id, "게임 UUID는 필수입니다.");
        this.seed = seed;
        this.cash = INITIAL_CASH;
        this.currentMonth = INITIAL_MONTH;
        this.status = GameStatus.PLAYING;
        this.playerName = null;
    }

    public UUID getId() {
        return id;
    }

    public long getSeed() {
        return seed;
    }

    public long getCash() {
        return cash;
    }

    public int getCurrentMonth() {
        return currentMonth;
    }

    public GameStatus getStatus() {
        return status;
    }

    public String getPlayerName() {
        return playerName;
    }
}
