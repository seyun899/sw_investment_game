-- 여기에 스키마 생성
USE project_db;

CREATE TABLE games (
    id BINARY(16) NOT NULL,
    seed BIGINT NOT NULL,
    progress_data JSON,
    create_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    ended_at DATETIME,
    PRIMARY KEY(id)
);

CREATE TABLE assets (
    id INT AUTO_INCREMENT NOT NULL,
    symbol VARCHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    initial_price INT NOT NULL DEFAULT 0,
    -- DECIMAL(5, 2) : 000.00 ~ 999.99까지 소수 저장 가능
    min_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0, 
    max_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0,
    PRIMARY KEY(id)
);

CREATE TABLE market_events (
    id INT AUTO_INCREMENT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description CHAR,
    grade INT NOT NULL DEFAULT 0,
    target_category VARCHAR(100) NOT NULL,
    impact_data JSON NOT NULL, 
    PRIMARY KEY(id)
);

CREATE TABLE lenderboard (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    player_name VARCHAR(50) NOT NULL,
    final_price INT NOT NULL,
    annual_return INT NOT NULL,
    PRIMARY KEY(id),
    FOREIGN KEY (game_id) REFERENCES games(id)
);

