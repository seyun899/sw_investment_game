-- 여기에 스키마 생성
USE project_db;

CREATE TABLE games (
    id BINARY(16) NOT NULL,
    seed BIGINT NOT NULL,
    progress_data JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL,
    ended_at DATETIME,
    PRIMARY KEY(id)
);

CREATE TABLE assets (
    id INT AUTO_INCREMENT NOT NULL,
    symbol VARCHAR(6) NOT NULL,
    asset_name VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    initial_price INT NOT NULL DEFAULT 0,
    -- DECIMAL(5, 2) : 000.00 ~ 999.99까지 소수 저장 가능
    min_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0.00, 
    max_change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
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

CREATE TABLE game_asset_prices (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    asset_id INT NOT NULL,
    current_price INT NOT NULL DEFAULT 0,
    PRIMARY KEY(id),
    UNIQUE(game_id),
    UNIQUE(asset_id),
    FOREIGN KEY (game_id) REFERENCES games(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id)
)

CREATE TABLE game_event_logs (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    event_id INT NOT NULL,
    month INT NOT NULL,
    impact_data JSON,
    created_at DATETIME NOT NULL,
    PRIMARY KEY(id),
    UNIQUE(game_id),
    UNIQUE(event_id),
    FOREIGN KEY (game_id) REFERENCES games(id),
    FOREIGN KEY (event_id) REFERENCES market_events(id)
)

CREATE TABLE game_price_history (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    asset_id INT NOT NULL,
    month INT NOT NULL,
    previous_price INT NOT NULL DEFAULT 0,
    current_price INT NOT NULL DEFAULT 0,
    change_rate DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY(id),
    UNIQUE(game_id),
    UNIQUE(asset_id),
    UNIQUE(month),
    FOREIGN KEY (game_id) REFERENCES games(id),
    FOREIGN KEY (asset_id) REFERENCES assets(id)
)

CREATE TABLE monthly_snapshots (
    id INT NOT NULL AUTO_INCREMENT,
    game_id BINARY(16) NOT NULL,
    month INT NOT NULL,
    cash INT,
    asset_value INT,
    total_assets INT,
    return_rate DECIMAL(7, 2) NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY(id),
    UNIQUE(game_id),
    UNIQUE(month),
    FOREIGN KEY (game_id) REFERENCES games(id)
)