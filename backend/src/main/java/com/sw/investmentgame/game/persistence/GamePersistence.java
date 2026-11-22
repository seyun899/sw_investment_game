package com.sw.investmentgame.game.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sw.investmentgame.game.domain.AssetCatalogItem;
import com.sw.investmentgame.game.domain.GameResult;
import com.sw.investmentgame.game.domain.LeaderboardEntry;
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

    public List<LeaderboardEntry> findLeaderboard() {
        record Row(String nickname, int totalAssets, BigDecimal returnRate) {}

        List<Row> rows = jdbc.query("""
                SELECT player_name, final_price, annual_return
                FROM vw_leaderboard_game
                ORDER BY annual_return DESC, final_price DESC
                """, (rs, rowNum) -> new Row(
                rs.getString("player_name"),
                rs.getInt("final_price"),
                rs.getBigDecimal("annual_return")
        ));

        List<LeaderboardEntry> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int rank = i + 1;
            if (i > 0) {
                Row prev = rows.get(i - 1);
                if (row.returnRate().compareTo(prev.returnRate()) == 0 && row.totalAssets() == prev.totalAssets()) {
                    rank = result.get(i - 1).rank();
                }
            }
            result.add(new LeaderboardEntry(rank, row.nickname(), row.totalAssets(), row.returnRate()));
        }
        return List.copyOf(result);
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