package com.sw.investmentgame.health;

import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.SchemaProperty;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Health", description = "백엔드 실행 상태 확인")
public class HealthController {

    @GetMapping("/api/health")
    @Operation(
            operationId = "getHealth",
            summary = "백엔드 헬스체크",
            description = "백엔드가 HTTP 요청에 응답할 수 있는지 확인합니다. "
                    + "DB 및 Market Engine 연결 상태는 검사하지 않습니다.")
    @ApiResponse(
            responseCode = "200",
            description = "백엔드 정상 응답",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(
                            type = "object",
                            requiredProperties = {"status"},
                            additionalProperties = Schema.AdditionalPropertiesValue.FALSE),
                    schemaProperties = @SchemaProperty(
                            name = "status",
                            schema = @Schema(
                                    type = "string",
                                    description = "백엔드 정상 응답 표시",
                                    allowableValues = {"UP"})),
                    examples = @ExampleObject(name = "success", value = "{\"status\":\"UP\"}")))
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
