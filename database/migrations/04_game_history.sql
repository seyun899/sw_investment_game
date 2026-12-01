USE project_db;
SET NAMES utf8mb4;

-- IDs identify assets and events as recorded in each game's catalogue snapshot.
CREATE TABLE IF NOT EXISTS game_asset_prices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BINARY(16) NOT NULL,
    asset_id INT NOT NULL,
    current_price BIGINT NOT NULL,
    UNIQUE KEY uq_game_asset (game_id, asset_id),
    FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS game_price_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BINARY(16) NOT NULL,
    asset_id INT NOT NULL,
    month INT NOT NULL,
    previous_price BIGINT NOT NULL,
    current_price BIGINT NOT NULL,
    change_rate DECIMAL(32,8) NOT NULL,
    UNIQUE KEY uq_game_asset_month (game_id, asset_id, month),
    FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS monthly_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BINARY(16) NOT NULL,
    month INT NOT NULL,
    cash BIGINT NOT NULL,
    asset_value DECIMAL(38,0) NOT NULL,
    total_assets DECIMAL(38,0) NOT NULL,
    return_rate DECIMAL(38,2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_game_month (game_id, month),
    FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS game_event_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    game_id BINARY(16) NOT NULL,
    event_type VARCHAR(16) NOT NULL,
    event_id VARCHAR(100) NOT NULL,
    month INT NOT NULL,
    impact_data JSON NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_game_event_month (game_id, event_type, event_id, month),
    FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE
);

-- Both ORM writes through vw_games and DB upgrades use this projection.
DROP TRIGGER IF EXISTS games_history_insert;
DROP TRIGGER IF EXISTS games_history_update;
DROP PROCEDURE IF EXISTS sync_game_history;
DELIMITER //
CREATE PROCEDURE sync_game_history(IN game_key BINARY(16), IN prior_state JSON, IN game_state JSON)
BEGIN
    DECLARE from_month INT DEFAULT 1;
    SET from_month = COALESCE(JSON_VALUE(prior_state, '$.currentMonth' RETURNING UNSIGNED), 1);

    IF NOT (JSON_EXTRACT(prior_state,'$.assets') <=> JSON_EXTRACT(game_state,'$.assets')) THEN
        INSERT INTO game_asset_prices (game_id, asset_id, current_price)
        SELECT game_key, a.asset_id, a.price
        FROM JSON_TABLE(game_state, '$.assets[*]' COLUMNS (
            asset_id INT PATH '$.id', price BIGINT PATH '$.price'
        )) a
        ON DUPLICATE KEY UPDATE current_price = a.price;
    END IF;

    IF NOT (JSON_EXTRACT(prior_state,'$.histories') <=> JSON_EXTRACT(game_state,'$.histories')) THEN
        INSERT INTO game_price_history (game_id, asset_id, month, previous_price, current_price, change_rate)
        SELECT game_key, h.asset_id, h.month, h.previous_price, h.price,
               ROUND((CAST(h.price AS DECIMAL(38,8)) - h.previous_price) * 100 / h.previous_price, 8) AS rate
        FROM (
            SELECT a.asset_id, point.month, point.price,
                   COALESCE(LAG(point.price) OVER (PARTITION BY a.asset_id ORDER BY point.month), point.price) AS previous_price
            FROM JSON_TABLE(game_state, '$.assets[*]' COLUMNS (asset_id INT PATH '$.id')) a
            JOIN JSON_TABLE(JSON_EXTRACT(game_state, CONCAT('$.histories."', a.asset_id, '"')), '$[*]' COLUMNS (
                month INT PATH '$.month', price BIGINT PATH '$.price'
            )) point ON TRUE
        ) h WHERE h.month >= from_month
        ON DUPLICATE KEY UPDATE previous_price = h.previous_price, current_price = h.price,
            change_rate = ROUND((CAST(h.price AS DECIMAL(38,8)) - h.previous_price) * 100 / h.previous_price, 8);
    END IF;

    IF NOT (JSON_EXTRACT(prior_state,'$.performanceHistory') <=> JSON_EXTRACT(game_state,'$.performanceHistory')) THEN
        INSERT INTO monthly_snapshots (game_id, month, cash, asset_value, total_assets, return_rate)
        SELECT game_key, s.month, s.cash, s.holdings, s.total, s.rate
        FROM JSON_TABLE(game_state, '$.performanceHistory[*]' COLUMNS (
            month INT PATH '$.month', cash BIGINT PATH '$.cash', holdings DECIMAL(38,0) PATH '$.holdingsValue',
            total DECIMAL(38,0) PATH '$.totalAssets', rate DECIMAL(38,2) PATH '$.returnRate'
        )) s WHERE s.month >= from_month
        ON DUPLICATE KEY UPDATE cash = s.cash, asset_value = s.holdings, total_assets = s.total, return_rate = s.rate;
    END IF;

    IF NOT (JSON_EXTRACT(prior_state,'$.eventHistory', '$.eventChain.specialEventHistory', '$.eventChain.surpriseHistory')
        <=> JSON_EXTRACT(game_state,'$.eventHistory', '$.eventChain.specialEventHistory', '$.eventChain.surpriseHistory')) THEN
        INSERT INTO game_event_logs (game_id, event_type, event_id, month, impact_data)
        SELECT game_key, src.kind, e.event_id, e.month, e.payload
        FROM (SELECT 'NORMAL' AS kind, JSON_EXTRACT(game_state, '$.eventHistory') AS events
              UNION ALL SELECT 'SPECIAL', JSON_EXTRACT(game_state, '$.eventChain.specialEventHistory')
              UNION ALL SELECT 'SURPRISE', JSON_EXTRACT(game_state, '$.eventChain.surpriseHistory')) src
        JOIN JSON_TABLE(COALESCE(src.events, JSON_ARRAY()), '$[*]' COLUMNS (
            event_id VARCHAR(100) PATH '$.eventId', month INT PATH '$.month', payload JSON PATH '$'
        )) e ON TRUE WHERE e.month >= from_month
        ON DUPLICATE KEY UPDATE impact_data = e.payload;
    END IF;
END//
CREATE TRIGGER games_history_insert AFTER INSERT ON games FOR EACH ROW
BEGIN
    IF NEW.progress_data IS NOT NULL THEN
        CALL sync_game_history(NEW.id, NULL, NEW.progress_data);
    END IF;
END//
CREATE TRIGGER games_history_update AFTER UPDATE ON games FOR EACH ROW
BEGIN
    IF NEW.progress_data IS NOT NULL THEN
        CALL sync_game_history(NEW.id, OLD.progress_data, NEW.progress_data);
    END IF;
END//

DROP PROCEDURE IF EXISTS backfill_game_history//
CREATE PROCEDURE backfill_game_history()
BEGIN
    DECLARE done BOOLEAN DEFAULT FALSE;
    DECLARE game_key BINARY(16);
    DECLARE saved JSON;
    DECLARE game_rows CURSOR FOR SELECT id, progress_data FROM games WHERE progress_data IS NOT NULL FOR UPDATE;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;
    OPEN game_rows;
    games_loop: LOOP
        FETCH game_rows INTO game_key, saved;
        IF done THEN LEAVE games_loop; END IF;
        CALL sync_game_history(game_key, NULL, saved);
    END LOOP;
    CLOSE game_rows;
END//
DELIMITER ;
START TRANSACTION;
CALL backfill_game_history();
COMMIT;
DROP PROCEDURE backfill_game_history;
