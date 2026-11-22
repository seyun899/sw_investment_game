package com.sw.investmentgame.game.application;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.sw.investmentgame.game.domain.GameProgress;
import com.sw.investmentgame.game.domain.MonthException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@Profile("db")
public class HttpMarketEngine implements MarketEngine {
    private final RestClient client;

    public HttpMarketEngine(RestClient.Builder builder,
            @Value("${market-engine.base-url:http://localhost:8081}") String baseUrl) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    record Quote(String assetId, long previousPrice, BigDecimal minChangeRate, BigDecimal maxChangeRate) {
    }

    record Request(int algorithmVersion, long seed, int month, List<Quote> assets) {
    }

    @Override
    public Map<String, Long> calculate(long seed, int month, List<GameProgress.Asset> assets) {
        JsonNode response;
        try {
            response = client.post().uri("/api/market/months")
                    .body(new Request(1, seed, month, assets.stream()
                            .map(asset -> new Quote(asset.id(), asset.price(), asset.minChangeRate(), asset.maxChangeRate())).toList()))
                    .retrieve().body(JsonNode.class);
        } catch (RestClientException exception) {
            throw new MonthException(MonthException.Reason.MARKET_ENGINE_UNAVAILABLE, "가격 계산 서비스를 사용할 수 없습니다.");
        }
        if (response == null || !response.path("algorithmVersion").isIntegralNumber()
                || !response.path("algorithmVersion").canConvertToInt() || response.path("algorithmVersion").intValue() != 1
                || !response.path("month").isIntegralNumber() || !response.path("month").canConvertToInt()
                || response.path("month").intValue() != month || !response.path("prices").isObject()) {
            throw invalidResponse();
        }
        Map<String, Long> prices = new HashMap<>();
        response.path("prices").fields().forEachRemaining(entry -> {
            JsonNode value = entry.getValue();
            if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0) {
                throw invalidResponse();
            }
            prices.put(entry.getKey(), value.longValue());
        });
        return prices;
    }

    private MonthException invalidResponse() {
        return new MonthException(MonthException.Reason.INVALID_MARKET_RESPONSE, "가격 계산 응답이 올바르지 않습니다.");
    }
}
