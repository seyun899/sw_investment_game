# 백엔드 개발 및 API 문서

## 실행

JDK 21이 필요합니다. `backend/`에서 Maven Wrapper를 실행합니다.
Windows에서는 `./mvnw` 대신 `mvnw.cmd`를 사용합니다.

```bash
./mvnw spring-boot:run
```

기본 포트는 8080입니다. `SERVER_PORT` 환경변수로 변경할 수 있습니다.
현재는 외부 DB 없이 실행할 수 있습니다.

## API 문서

기본 포트로 실행한 경우 다음 주소에서 확인할 수 있습니다.

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

Swagger UI는 `/swagger-ui/index.html`로 이동하며, API를 선택한 뒤
**Try it out → Execute**로 요청을 보낼 수 있습니다.
포트를 변경했다면 문서 주소의 포트도 변경합니다.

문서는 코드의 API 경로와 OpenAPI 어노테이션에서 자동 생성됩니다.
현재 구현된 `/api/**` 경로만 포함하며, API 계약을 변경할 때 설명과 예시도 함께 갱신합니다.

## 헬스체크

```bash
curl -i http://localhost:8080/api/health
```

HTTP 200, `Content-Type: application/json`으로 다음 응답을 반환합니다.

```json
{"status":"UP"}
```

`status`는 필수 문자열이며 현재 정상 응답값은 `UP`입니다.
이 API는 백엔드가 HTTP 요청에 응답할 수 있는지 확인합니다.
DB나 Market Engine의 연결 상태를 검사하지 않습니다.

## 검증

```bash
./mvnw --batch-mode --no-transfer-progress verify
```

테스트와 실행 JAR 패키징을 수행합니다. 같은 테스트가 `backend-tests` CI에서도 실행됩니다.
