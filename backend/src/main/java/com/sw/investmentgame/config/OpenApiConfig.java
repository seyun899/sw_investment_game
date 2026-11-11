package com.sw.investmentgame.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI investmentGameOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("가상 투자 시뮬레이션 게임 API")
                        .description("현재 구현된 백엔드 API 명세입니다.")
                        .version("0.0.1"));
    }
}
