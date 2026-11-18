# Market Engine

Java 21 / Spring Boot 3.5.16 / Maven의 독립 서비스입니다. DB 없이 결정적인 월별 가격만 계산합니다.

```bash
./mvnw --batch-mode --no-transfer-progress -DfailIfNoTests=true verify
./mvnw spring-boot:run
```

기본 포트는 8081이며 SERVER_PORT로 변경합니다. 헬스체크는 GET /api/health입니다.

내부 POST /api/market/months 요청:

```json
{"algorithmVersion":1,"seed":-9223372036854775808,"month":2,
 "assets":[{"assetId":"1","previousPrice":10000,"minChangeRate":10,"maxChangeRate":10}]}
```

응답은 `{"algorithmVersion":1,"month":2,"prices":{"1":11000}}`입니다.
상태를 저장하지 않으며 입력이 같으면 결과가 같습니다. 거래·월 진행·종료 결정은 백엔드가 담당합니다.
알고리즘 및 통합 실행은 [월 진행 API 문서](../backend/docs/monthly-api.md)를 참고합니다.
