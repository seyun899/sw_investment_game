# GitHub Actions 검증 구성

기준: develop `a918832b2f800e626fbd3f3d244b23e85a489b3b`. 게임 기능, UI, 비즈니스 로직, 가격 계산, 밸런스, API, DB 구조, Docker 파일과 기존 테스트 본문은 수정하지 않는다.

## 실행 조건

모든 Workflow는 관련 경로 변경에 대해 다음 조건으로 실행된다.

- PR 대상: develop, main, release, release/**, feature/backend
- push 대상: develop, main, release, release/**
- workflow_dispatch: 수동 전체 재검증
- 모든 .github/workflows/** 변경은 6개 모두 재검증한다.
- 기능 브랜치는 PR에서 실행하여 동일 커밋의 push + PR 중복을 줄인다.
- 동일 Workflow/ref의 이전 실행은 새 커밋에서 취소한다.
- 경로 필터는 서로 다른 서비스의 불필요한 실행을 줄인다. backend 변경은 API·도메인·통합 영향 때문에 여러 검증을 실행한다.

| Workflow | 관련 경로 (공통 Workflow 경로 외) | 세부 검증 |
| --- | --- | --- |
| Backend Test | backend/** | 보안·현재 사용자, OpenAPI, 이벤트 API, 게임 생성·거래·진행·월말정산·성과·포트폴리오, 퀘스트 서비스·조건, Health 단위 테스트 및 JAR 빌드 |
| Frontend Test | frontend/**, backend/src/main/**, scripts/repair-catalog-encoding* | 기존 test:game 10개 파일 전체, 카탈로그 인코딩 복구 테스트, ESLint, TypeScript 검사 및 Vite 빌드 |
| Market Engine Test | market-engine/**, backend/** | 시장 엔진 전체 테스트 및 빌드; 백엔드 MarketEventTest, NormalEventTest, EventChainTest, QuestEventTest |
| Database Integration Test | backend/**, database/** | 기존 MySQL 8.4 Testcontainers/Failsafe 통합 테스트 전체 |
| Compose Smoke Test | *compose*.yml, backend/**, frontend/**, market-engine/**, database/**, scripts/verify-event-chain.py | 기존 Docker Compose 빌드·실행·48개 종목 초기화 비교·프론트 프록시 API·게임 생성/월 진행/재조회/정산 확인·뉴스 체인·12개월 게임 수명주기·결과 제출 |
| Game Balance Test | backend/**, market-engine/**, scripts/QuestBalanceSimulation.java | *BalanceTest와 기존 QuestBalanceSimulation.java; 1,000개 시드 이벤트 분포 및 5개 시나리오 × 1,000개 시드 × 7턴 경제 시뮬레이션 |

## 기존 검증 보존과 분담

이전 backend-tests.yml의 시장 엔진 verify → Market Engine Test.
백엔드 Surefire의 기본 이름 패턴 Test*, *Test, *Tests, *TestCase를 유지한다.
그중 MarketEventTest/NormalEventTest/EventChainTest/QuestEventTest만 Market Engine Test에서 실행하고, *BalanceTest는 Game Balance Test에서 실행한다.
나머지는 Backend Test에서 실행한다. 기존 GameApiMySqlIT는 Database Integration Test의 mysql-integration 프로필과 Failsafe로 실행한다.
모든 Java 테스트 실행에는 failIfNoTests=true를 적용한다.
DB Workflow는 test-compile 이후 failsafe:integration-test와 failsafe:verify를 모두 실행하여 통합 테스트 실패를 빌드 실패로 반영한다.

이전 backend-tests.yml의 QuestBalanceSimulation.java → Game Balance Test.
시뮬레이션은 실제 backend와 market-engine의 클래스를 사용하며, 시드 수·48개 종목·중앙값 1,500만~2,000만 원 기준을 유지한다.
EventChainBalanceTest의 이벤트 수, 발생 게임 수, 모든 이벤트 발생 제한, 이벤트별 최소 발생 기준도 유지한다.

이전 compose-smoke.yml의 카탈로그 인코딩 복구 테스트 → Frontend Test.
나머지 Compose 검증 명령과 정리 단계는 유지한다. compose 파일과 DB 파일은 변경하지 않는다.
GameApiMySqlIT는 엔진 스텁을 쓰는 DB/API 검증이고, Compose는 실제 market-engine 컨테이너를 포함한 전체 경로 검증이므로 둘 다 필요하다.

Frontend Test는 기존 프론트엔드 10개 테스트 파일 전체와 기존 npm lint/build 스크립트를 새로 CI에서 실행한다.
프론트엔드 테스트가 백엔드 이벤트 카탈로그·seed-assets.sql과의 일치 여부도 확인하므로 backend/src/main/** 변경 시에도 실행한다.
추가하는 Node 기반 Actions는 Node 24 지원 버전을 커밋 SHA로 고정한다.
검사 실패를 숨기는 continue-on-error, 테스트 삭제, assertion 완화, skip 플래그를 추가하지 않는다.

## 결과와 증거

PR Checks에서 6개 Workflow를 개별 확인할 수 있다. Java 단위·통합 결과 XML/TXT, 밸런스 JSON, Compose 게임/정산/종목 비교 결과는 해당 실행의 Artifacts에 14일 보관한다.
Frontend 테스트·정적 검사·빌드 출력과 Compose 전체 수명주기 출력은 단계별 로그에서 확인한다.
PR 본문에는 최종 실행 SHA, 6개 실제 실행 결과/링크와 실패 분석을 기록한다.
경로 필터로 실행되지 않은 검증을 성공으로 계산하지 않는다.

## 운영 주의사항

Workflow 추가만으로 GitHub branch protection의 필수 체크 목록은 변경되지 않는다.
기존 backend-tests/Compose game smoke test 체크 이름을 필수 체크로 지정했다면 새 체크 이름으로 별도 갱신해야 한다.
workflow_dispatch는 Workflow가 기본 브랜치에 등록되어야 UI/API에서 사용할 수 있으므로 최초 도입 검증은 PR 이벤트로 실행한다.
기능 브랜치의 PR 전 push는 자동 실행하지 않으며, PR 생성/갱신 시 관련 검증을 실행한다.
프론트엔드 검사 등에서 실제 게임 코드 문제가 발견되면 이 CI 변경 범위에서 임의로 수정하지 않고 PR에 원인과 필요한 수정을 기록한다.
