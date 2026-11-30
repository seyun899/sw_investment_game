# sw_investment_game

## 회원과 게스트 게임

회원가입과 로그인은 시작 화면에서 진행합니다. 회원 게임은 같은 계정으로 열 수 있으며, 랭킹에는 가입 시 저장한 플레이어 이름을 사용합니다. 게스트로 시작하면 게임 UUID로 이어하고 12월 결산 후 닉네임을 입력합니다.

Compose 실행 전 루트 `.env`의 `JWT_SECRET`에 `openssl rand -base64 32`로 생성한 값을 저장하세요. 백엔드를 재시작할 때도 같은 값을 사용해야 기존 로그인 토큰이 유효합니다.

새 MySQL 볼륨은 회원 테이블을 자동 생성합니다. 기존 볼륨을 업그레이드할 때는 MySQL이 실행된 상태에서 다음 명령을 실행한 뒤 백엔드를 기동하세요. 기존 게임의 소유자는 게스트로 유지됩니다.

```sh
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot project_db' < database/migrations/02_member_accounts.sql
```
