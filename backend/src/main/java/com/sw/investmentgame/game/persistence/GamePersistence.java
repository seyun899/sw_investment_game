package com.sw.investmentgame.game.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sw.investmentgame.game.domain.AssetCatalogItem;
import com.sw.investmentgame.game.domain.GameResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Profile("db")
public class GamePersistence {

    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;

    public GamePersistence(EntityManager entityManager, JdbcTemplate jdbc) {
        this.entityManager = entityManager;
        this.jdbc = jdbc;
    }

    public void insertResult(GameResult result) {
        jdbc.update("""
                INSERT INTO vw_leaderboard (game_id, player_name, final_price, annual_return)
                VALUES (UUID_TO_BIN(?), ?, ?, ?)
                """, result.gameId().toString(), result.nickname(), result.totalAssets(), result.returnRate());
    }

    public List<AssetCatalogItem> findAssetCatalog() {
        return entityManager.createQuery("select a from AssetEntity a order by a.id", AssetEntity.class)
                .getResultList().stream().map(AssetEntity::toCatalogItem).toList();
    }

    public void insert(GameEntity game) {
        entityManager.persist(game);
        entityManager.flush();
    }

    public Optional<GameEntity> find(UUID id) {
        return Optional.ofNullable(entityManager.find(GameEntity.class, id));
    }

    public Optional<GameEntity> findForUpdate(UUID id) {
        return Optional.ofNullable(entityManager.find(GameEntity.class, id, LockModeType.PESSIMISTIC_WRITE));
    }
}
