package com.sw.investmentgame.game.persistence;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.sw.investmentgame.game.domain.QuestDefinition;

import jakarta.persistence.EntityManager;



// 퀘스트 정의와 연결된 보상 이벤트 정보를 DB에서 조회한다.
@Repository
@Profile("db")
public class QuestPersistence {

    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;

    public QuestPersistence(EntityManager entityManager, JdbcTemplate jdbc) {
        this.entityManager = entityManager;
        this.jdbc = jdbc;
    }

    public List<QuestDefinition> findAll() {

        List<QuestEntity> entities = entityManager.createQuery(
                "select q from QuestEntity q order by q.id",
                QuestEntity.class
        ).getResultList();

        Map<Integer, List<String>> rewardEventIds = new HashMap<>();

        jdbc.query("""
                SELECT quest_id, event_id
                FROM vw_quest_reward_events
                ORDER BY quest_id, event_id
                """, rs -> {
            int questId = rs.getInt("quest_id");
            String eventId = rs.getString("event_id");

            rewardEventIds
                    .computeIfAbsent(questId, key -> new ArrayList<>())
                    .add(eventId);
        });

        return entities.stream()
                .map(entity -> new QuestDefinition(
                        entity.getId(),
                        entity.getName(),
                        entity.getDescription(),
                        entity.getConditionType(),
                        entity.getTargetValue(),
                        rewardEventIds.getOrDefault(entity.getId(), List.of())
                ))
                .toList();
    }
}