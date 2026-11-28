-- 여기에 유저 정보, 권한 설정

CREATE USER 'investment_app'@'%'
IDENTIFIED BY '1111';

-- 데이터 조회
GRANT SELECT ON project_db.vw_users
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_games
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_assets
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_market_events
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_leaderboard_game
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_quests
TO 'investment_app'@'%';

GRANT SELECT ON project_db.vw_quests_events
TO 'investment_app'@'%';

-- 신규 유저 생성
GRANT INSERT ON project_db.vw_users
TO 'investment_app'@'%';

-- 신규 게임 생성
GRANT INSERT ON project_db.vw_games
TO 'investment_app'@'%';

-- 게임 진행 상황 및 종료 시각 변경
GRANT UPDATE (progress_data, ended_at)
ON project_db.vw_games
TO 'investment_app'@'%';

-- 리더보드 기록 생성
GRANT INSERT ON project_db.vw_leaderboard
TO 'investment_app'@'%';