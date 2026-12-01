package com.sw.investmentgame.auth.persistence;

import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;

@Repository
@Profile("db")
public class UserPersistence {

    private final EntityManager entityManager;

    public UserPersistence(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<UserEntity> findByUsername(String username) {
        return entityManager.createQuery(
                "select u from UserEntity u where u.username = :username",
                UserEntity.class
        )
        .setParameter("username", username)
        .getResultStream()
        .findFirst();
    }

    public boolean existsByUsername(String username) {
        return !entityManager.createQuery(
                "select u.id from UserEntity u where u.username = :username",
                Integer.class
        )
        .setParameter("username", username)
        .setMaxResults(1)
        .getResultList()
        .isEmpty();
    }

    public void insert(UserEntity user) {
        entityManager.persist(user);
        entityManager.flush();
    }

    public Optional<UserEntity> findById(Integer userId) {
        return Optional.ofNullable(
                entityManager.find(UserEntity.class, userId)
        );
    }
}
