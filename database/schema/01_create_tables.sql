-- 여기에 스키마 생성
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
    id BINARY(16) NOT NULL,
    user_id INT NULL,
    seed BIGINT NOT NULL,
    progress_data JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL,
    ended_at DATETIME,
    PRIMARY KEY(id),
    CONSTRAINT fk_games_users
        FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE assets (
    id INT AUTO_INCREMENT NOT NULL,
    symbol VARCHAR(6) NOT NULL,
    asset_name VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    initial_price INT NOT NULL DEFAULT 0,
    -- DECIMAL(5, 2) : 000.00 ~ 999.99까지 소수 저장 가능
    min_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0, 
    max_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0,
    CHECK (min_change_rate <= max_change_rate),
    PRIMARY KEY(id),
    UNIQUE(symbol)
);

CREATE TABLE market_events (
    id INT AUTO_INCREMENT NOT NULL,
    event_name VARCHAR(100) NOT NULL,
    event_description TEXT,
    grade INT NOT NULL DEFAULT 0,
    target_category VARCHAR(100) NOT NULL,
    impact_data JSON NOT NULL, 
    PRIMARY KEY(id)
);

CREATE TABLE leaderboard (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    player_name VARCHAR(50) NOT NULL,
    final_price INT NOT NULL,
    annual_return DECIMAL(7, 2) NOT NULL,
    PRIMARY KEY(id),
    UNIQUE(game_id),
    FOREIGN KEY (game_id) REFERENCES games(id)
);

CREATE TABLE quests (
    id INT AUTO_INCREMENT NOT NULL,
    quest_name VARCHAR(100) NOT NULL,
    quest_description TEXT,
    condition_type VARCHAR(50) NOT NULL,
    target_value BIGINT NOT NULL,
    PRIMARY KEY(id)
);

CREATE TABLE quest_reward_events (
    quest_id INT NOT NULL,
    event_id VARCHAR(100) NOT NULL,

    PRIMARY KEY(quest_id, event_id),

    CONSTRAINT fk_quest_reward_events_quest
        FOREIGN KEY (quest_id) REFERENCES quests(id)
);