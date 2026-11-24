-- 여기에 뷰 생성

CREATE VIEW vw_games AS
SELECT 
    id,
    seed,
    progress_data,
    created_at,
    ended_at
FROM games;

CREATE VIEW vw_assets AS
SELECT
    id,
    symbol,
    asset_name AS name,
    category,
    initial_price,
    min_change_rate,
    max_change_rate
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

CREATE VIEW vw_leaderboard AS
SELECT 
    id,
    game_id,
    player_name,
    final_price,
    annual_return
FROM leaderboard;

CREATE VIEW vw_leaderboard_game AS
SELECT
    l.id AS leaderboard_id,
    g.id AS game_id,
    l.player_name AS player_name,
    g.seed AS game_seed,
    l.final_price AS final_price,
    l.annual_return AS annual_return,
    g.created_at AS created_at,
    g.ended_at AS ended_at
FROM leaderboard AS l
INNER JOIN games AS g
    ON l.game_id = g.id;

CREATE VIEW vw_quests AS
SELECT
    id,
    quest_name AS name,
    quest_description AS description,
    condition_type,
    target_value
FROM quests;

CREATE VIEW vw_quest_reward_events AS
SELECT
    quest_id
    event_id
FROM quest_reward_events

CREATE VIEW vw_quests_events AS
SELECT
    r.quest_id AS quest_id,
    m.id AS event_id,
    m.event_name AS name,
    m.event_description AS description,
    m.grade AS grade,
    m.target_category AS target_category,
    m.impact_data AS impact_data
FROM quest_reward_events AS r
INNER JOIN market_events AS m
    ON r.event_id = m.id;