# sw_investment_game

## 회원과 게스트 게임

회원가입과 로그인은 시작 화면에서 진행합니다. 회원 게임은 같은 계정으로 열 수 있으며, 랭킹에는 가입 시 저장한 플레이어 이름을 사용합니다. 게스트로 시작하면 게임 UUID로 이어하고 12월 결산 후 닉네임을 입력합니다.

Compose 실행 전 루트 `.env`의 `JWT_SECRET`에 `openssl rand -base64 32`로 생성한 값을 저장하세요. 백엔드를 재시작할 때도 같은 값을 사용해야 기존 로그인 토큰이 유효합니다.

새 MySQL 볼륨은 회원, 퀘스트, 게임별 이력 테이블을 자동 생성합니다. 기존 볼륨을 업그레이드할 때는 백엔드 쓰기를 멈추고 MySQL이 실행된 상태에서 아래 마이그레이션을 순서대로 적용한 뒤 백엔드를 기동하세요. 기존 게임의 소유자는 게스트로 유지됩니다.

```sh
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot project_db' < database/migrations/02_member_accounts.sql
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot project_db' < database/migrations/03_quests.sql
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot project_db' < database/migrations/04_game_history.sql
```

게임을 저장할 때 MySQL 트리거가 같은 트랜잭션에서 종목별 현재가, 월별 가격, 자산 스냅샷, 일반·특수·돌발 이벤트를 기록합니다. 이력 마이그레이션은 기존 게임 JSON에 남아 있는 기록도 복원합니다.
