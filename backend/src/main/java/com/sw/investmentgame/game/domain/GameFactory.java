package com.sw.investmentgame.game.domain;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class GameFactory {

    private final Supplier<UUID> idGenerator;
    private final LongSupplier seedGenerator;

    public GameFactory() {
        this(UUID::randomUUID, new SecureRandom()::nextLong);
    }

    public GameFactory(Supplier<UUID> idGenerator, LongSupplier seedGenerator) {
        this.idGenerator = Objects.requireNonNull(idGenerator, "UUID 생성기는 필수입니다.");
        this.seedGenerator = Objects.requireNonNull(seedGenerator, "시드 생성기는 필수입니다.");
    }

    public Game create() {
        return new Game(idGenerator.get(), seedGenerator.getAsLong());
    }
}
