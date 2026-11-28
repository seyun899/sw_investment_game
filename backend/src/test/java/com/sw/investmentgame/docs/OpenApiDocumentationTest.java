package com.sw.investmentgame.docs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("OpenAPI 문서에 헬스체크 정상 응답 계약과 예시가 포함된다")
    void describesHealthEndpoint() throws Exception {
        String responsePath = "$.paths['/api/health'].get.responses['200'].content['application/json']";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi", startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("가상 투자 시뮬레이션 게임 API"))
                .andExpect(jsonPath("$.paths['/api/health'].get.operationId").value("getHealth"))
                .andExpect(jsonPath(responsePath + ".schema.required", hasItem("status")))
                .andExpect(jsonPath(responsePath + ".schema.properties.status.type").value("string"))
                .andExpect(jsonPath(responsePath + ".schema.properties.status.enum", hasItem("UP")))
                .andExpect(jsonPath(responsePath + ".examples.success.value.status").value("UP"));
    }

    @Test
    @DisplayName("Swagger UI 진입 경로에서 문서 화면으로 이동한다")
    void redirectsToSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    @Test
    @DisplayName("Swagger UI 화면과 실행에 필요한 스크립트를 제공한다")
    void servesSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Swagger UI")))
                .andExpect(content().string(containsString("swagger-ui-bundle.js")));

        mockMvc.perform(get("/swagger-ui/swagger-ui-bundle.js"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/swagger-ui/swagger-initializer.js"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Swagger UI가 백엔드의 OpenAPI 문서를 사용한다")
    void pointsSwaggerUiToBackendDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
    }
}
