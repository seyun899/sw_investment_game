package com.sw.investmentgame.game.persistence;

import java.util.UUID;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.GameStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "vw_games")
public class GameEntity {

    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "id", length = 16, nullable = false, updatable = false)
    private UUID id;

    // 로그인&회원가입
    @Column(name = "user_id", updatable = false)
    private Integer userId;

    @Column(name = "seed", nullable = false, updatable = false)
    private long seed;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "progress_data", columnDefinition = "json")
    private GameProgress progress;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    protected GameEntity() {
    }

    public GameEntity(UUID id, long seed, GameProgress progress) {
        this(id, null, seed, progress);
    }

    public GameEntity(UUID id, Integer userId, long seed, GameProgress progress) {
        this.id = id;

        // 로그인&회원가입
        this.userId = userId;

        this.seed = seed;
        this.progress = progress;
    }

    public UUID getId() {
        return id;
    }

    public GameProgress getProgress() {
        return progress;
    }

    // 로그인&회원가입
    public Integer getUserId() {
        return userId;
    }

    public long getSeed() {
        return seed;
    }

    public void updateProgress(GameProgress progress) {
        if (this.progress.status() == GameStatus.PLAYING && progress.status() == GameStatus.FINISHED) {
            endedAt = LocalDateTime.now(ZoneOffset.UTC);
        }
        this.progress = progress;
    }
}
