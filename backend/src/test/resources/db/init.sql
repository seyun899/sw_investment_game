-- Isolated test fixture based on feature/db-schema commit 9d0755d.
-- This is not a production migration and is only copied into a disposable MySQL container.
USE project_db;

CREATE TABLE users (
    id INT AUTO_INCREMENT NOT NULL,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    player_name VARCHAR(50) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username)
);

CREATE TABLE games (
    id BINARY(16) NOT NULL PRIMARY KEY,
    user_id INT NULL,
    seed BIGINT NOT NULL,
    progress_data JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL,
    ended_at DATETIME,
    CONSTRAINT fk_games_users
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE assets (
    id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
    symbol VARCHAR(6) NOT NULL UNIQUE,
    asset_name VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    initial_price INT NOT NULL DEFAULT 0,
    min_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0,
    max_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0,
    CHECK (min_change_rate <= max_change_rate)
);

CREATE TABLE market_events (
    id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
    event_name VARCHAR(100) NOT NULL,
    event_description TEXT,
    grade INT NOT NULL DEFAULT 0,
    target_category VARCHAR(100) NOT NULL,
    impact_data JSON NOT NULL
);

CREATE TABLE quests (
    id INT AUTO_INCREMENT NOT NULL PRIMARY KEY,
    quest_name VARCHAR(100) NOT NULL,
    quest_description TEXT,
    condition_type VARCHAR(50) NOT NULL,
    target_value BIGINT NOT NULL
);

CREATE TABLE quest_reward_events (
    quest_id INT NOT NULL,
    event_id VARCHAR(100) NOT NULL,

    PRIMARY KEY (quest_id, event_id),

    CONSTRAINT fk_quest_reward_events_quest
        FOREIGN KEY (quest_id) REFERENCES quests(id)
);

CREATE VIEW vw_users AS
SELECT id, username, password, player_name, created_at
FROM users;

CREATE VIEW vw_games AS
SELECT id, user_id, seed, progress_data, created_at, ended_at
FROM games;

CREATE TABLE leaderboard (
    id INT AUTO_INCREMENT PRIMARY KEY,
    game_id BINARY(16) NOT NULL UNIQUE,
    player_name VARCHAR(50) NOT NULL,
    final_price INT NOT NULL,
    annual_return DECIMAL(7, 2) NOT NULL,
    FOREIGN KEY (game_id) REFERENCES games(id)
);

CREATE VIEW vw_leaderboard AS
SELECT id, game_id, player_name, final_price, annual_return FROM leaderboard;

CREATE VIEW vw_leaderboard_game AS
SELECT l.id AS leaderboard_id, g.id AS game_id, l.player_name, g.seed AS game_seed,
       l.final_price, l.annual_return, g.created_at, g.ended_at
FROM leaderboard AS l INNER JOIN games AS g ON l.game_id = g.id;

CREATE VIEW vw_assets AS
SELECT id, symbol, asset_name AS name, category, initial_price, min_change_rate, max_change_rate
FROM assets;

CREATE VIEW vw_market_events AS
SELECT
    id,
    event_name AS name,
    event_description AS description,
    grade,
    target_category,
    impact_data
FROM market_events;

CREATE VIEW vw_quests AS
SELECT
    id,
    quest_name AS name,
    quest_description AS description,
    condition_type,
    target_value
FROM quests;

CREATE VIEW vw_quest_reward_events AS
SELECT quest_id, event_id
FROM quest_reward_events;

-- Match the application privileges from the DB team's views-only access policy.
CREATE USER 'testapp'@'%' IDENTIFIED BY 'test-password';
GRANT SELECT, INSERT ON project_db.vw_users TO 'testapp'@'%';
GRANT SELECT, INSERT ON project_db.vw_games TO 'testapp'@'%';
GRANT UPDATE (progress_data, ended_at) ON project_db.vw_games TO 'testapp'@'%';
GRANT SELECT ON project_db.vw_assets TO 'testapp'@'%';
GRANT INSERT ON project_db.vw_leaderboard TO 'testapp'@'%';
GRANT SELECT ON project_db.vw_leaderboard_game TO 'testapp'@'%';
GRANT SELECT ON project_db.vw_market_events TO 'testapp'@'%';
GRANT SELECT ON project_db.vw_quests TO 'testapp'@'%';
GRANT SELECT ON project_db.vw_quest_reward_events TO 'testapp'@'%';