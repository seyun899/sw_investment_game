package com.sw.investmentgame.game.persistence;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;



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

        Map<Integer, List<Integer>> rewardEventIds = new HashMap<>();

        jdbc.query("""
                SELECT quest_id, event_id
                FROM quest_reward_events
                ORDER BY quest_id, event_id
                """, rs -> {
            int questId = rs.getInt("quest_id");
            int eventId = rs.getInt("event_id");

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
                        entity.getConditionData(),
                        rewardEventIds.getOrDefault(entity.getId(), List.of())
                ))
                .toList();
    }
}

