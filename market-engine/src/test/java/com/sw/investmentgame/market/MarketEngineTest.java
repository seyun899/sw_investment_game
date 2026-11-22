package com.sw.investmentgame.market;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MarketEngineTest {
    @Autowired MockMvc mvc;

    @Test
    void sameInputsAreReproducibleAndIndependentOfAssetOrder() {
        var a = quote("1", 10000, "-5.00", "8.00");
        var b = quote("2", 20000, "-5.00", "8.00");
        var first = MarketCalculator.calculate(new MarketCalculator.Input(1, Long.MIN_VALUE, 2, List.of(a, b)));
        // Algorithm v1 regression vector: change the version before changing these outputs.
        assertThat(first.prices()).isEqualTo(Map.of("1", 10587L, "2", 20948L));
        assertThat(MarketCalculator.calculate(new MarketCalculator.Input(1, Long.MIN_VALUE, 2, List.of(b, a))))
                .isEqualTo(first);
        assertThat(MarketCalculator.calculate(new MarketCalculator.Input(1, Long.MIN_VALUE, 2, List.of(a, b))))
                .isEqualTo(first);
        assertThat(first.prices().get("1")).isBetween(9500L, 10800L);
        assertThat(first.prices().get("2")).isBetween(19000L, 21600L);
        assertThat(MarketCalculator.calculate(new MarketCalculator.Input(1, Long.MAX_VALUE, 3, List.of(a, b))).prices())
                .isNotEqualTo(first.prices());
    }

    @Test
    void fixedRatesRoundToWonAndNeverProduceZeroPrice() {
        var result = MarketCalculator.calculate(new MarketCalculator.Input(1, 0L, 2,
                List.of(quote("a", 105, "10", "10"), quote("b", 123, "-100", "-100"), quote("c", 20000, "0", "0"))));
        assertThat(result.prices()).isEqualTo(Map.of("a", 116L, "b", 1L, "c", 20000L));
    }

    @Test
    void rejectsDuplicateAssetsAndOverflow() {
        var quote = quote("a", 10000, "0", "1");
        assertThatIllegalArgumentException().isThrownBy(() -> MarketCalculator.calculate(
                new MarketCalculator.Input(1, 0L, 2, List.of(quote, quote))));
        assertThatIllegalArgumentException().isThrownBy(() -> MarketCalculator.calculate(
                new MarketCalculator.Input(1, 0L, 2, List.of(quote("a", Long.MAX_VALUE, "10", "10")))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-100.01", "1000", "0.001"})
    void rejectsUnsupportedRateRanges(String rate) {
        assertThatIllegalArgumentException().isThrownBy(() -> MarketCalculator.calculate(new MarketCalculator.Input(1, 0L, 2,
                List.of(quote("a", 10000, rate, rate)))));
    }

    @Test
    void exposesInternalContractAndHealth() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(post("/api/market/months").contentType(MediaType.APPLICATION_JSON).content("""
                {"algorithmVersion":1,"seed":-9223372036854775808,"month":2,
                 "assets":[{"assetId":"1","previousPrice":10000,"minChangeRate":10,"maxChangeRate":10}]}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.algorithmVersion").value(1))
                .andExpect(jsonPath("$.month").value(2)).andExpect(jsonPath("$.prices['1']").value(11000));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "{\"algorithmVersion\":2,\"seed\":1,\"month\":2,\"assets\":[]}",
            "{\"algorithmVersion\":1,\"seed\":1,\"month\":13,\"assets\":[]}", "{\"seed\":1.5}"})
    void rejectsInvalidHttpRequests(String body) throws Exception {
        mvc.perform(post("/api/market/months").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("MARKET_REQUEST_INVALID"));
    }

    private static MarketCalculator.Quote quote(String id, long price, String min, String max) {
        return new MarketCalculator.Quote(id, price, new BigDecimal(min), new BigDecimal(max));
    }
}
