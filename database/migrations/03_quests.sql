USE project_db;
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS quests (
    id INT AUTO_INCREMENT NOT NULL,
    quest_name VARCHAR(100) NOT NULL,
    quest_description TEXT,
    condition_type VARCHAR(50) NOT NULL,
    target_value BIGINT NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE IF NOT EXISTS quest_reward_events (
    quest_id INT NOT NULL,
    event_id VARCHAR(100) NOT NULL,

    PRIMARY KEY(quest_id, event_id),

    CONSTRAINT fk_quest_reward_events_quest
        FOREIGN KEY (quest_id) REFERENCES quests(id)
);
CREATE OR REPLACE VIEW vw_quests AS
SELECT
    id,
    quest_name AS name,
    quest_description AS description,
    condition_type,
    target_value
FROM quests;

CREATE OR REPLACE VIEW vw_quest_reward_events AS
SELECT
    quest_id,
    event_id
FROM quest_reward_events;
INSERT INTO quests (id, quest_name, quest_description, condition_type, target_value)
SELECT 1, '총자산 2,000만 원 달성', '현금과 보유 종목 평가액을 합해 2,000만 원을 모으세요.', 'ASSET_VALUE', 20000000
WHERE NOT EXISTS (SELECT 1 FROM quests WHERE id = 1);
INSERT IGNORE INTO quest_reward_events (quest_id, event_id)
VALUES (1,'q01'), (1,'q02'), (1,'q03'), (1,'q04'), (1,'q05'), (1,'q06');
GRANT SELECT ON project_db.vw_quests TO 'investment_app'@'%';
GRANT SELECT ON project_db.vw_quest_reward_events TO 'investment_app'@'%';
