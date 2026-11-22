package com.sw.investmentgame.game.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sw.investmentgame.game.domain.AssetCatalogItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("db")
public class GamePersistence {

    @PersistenceContext
    private EntityManager entityManager;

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
