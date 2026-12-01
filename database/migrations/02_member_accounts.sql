USE project_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    player_name VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_users_username (username)
);

-- Existing guest saves have a NULL owner. Check before changing a reused volume.
SET @add_owner = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'games' AND column_name = 'user_id'
), 'SELECT 1', 'ALTER TABLE games ADD COLUMN user_id INT NULL, ADD CONSTRAINT fk_games_users FOREIGN KEY (user_id) REFERENCES users(id)');
PREPARE add_owner FROM @add_owner;
EXECUTE add_owner;
DEALLOCATE PREPARE add_owner;

CREATE OR REPLACE VIEW vw_games AS
SELECT id, user_id, seed, progress_data, created_at, ended_at FROM games;

CREATE OR REPLACE VIEW vw_users AS
SELECT id, username, password, player_name, created_at FROM users;

GRANT SELECT, INSERT ON project_db.vw_users TO 'investment_app'@'%';
