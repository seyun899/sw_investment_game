package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.game.application.GameService;
import com.sw.investmentgame.game.application.MarketEngine;
import com.sw.investmentgame.game.domain.*;
import com.sw.investmentgame.game.persistence.GameEntity;
import com.sw.investmentgame.game.persistence.GamePersistence;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exercises production controller/service/domain, without pretending to verify a database transaction. */
class EventChainApiTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final UUID id = UUID.randomUUID();
    private final GamePersistence persistence = mock(GamePersistence.class);
    private final MarketEngine engine = mock(MarketEngine.class);
    private GameEntity entity;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        var factory = new GameFactory(UUID::randomUUID, () -> 123);
        var state = GameProgress.start(factory.create(), List.of(new AssetCatalogItem(1, "T", "테스트", "기술", 10000,
                new BigDecimal("-5"), new BigDecimal("5"))));
        entity = new GameEntity(id, 123, state);
        when(persistence.findForUpdate(id)).thenReturn(Optional.of(entity));
        when(persistence.find(id)).thenReturn(Optional.of(entity));
        when(engine.calculate(anyLong(), anyInt(), anyList())).thenAnswer(call -> ((List<GameProgress.Asset>) call.getArgument(2))
                .stream().collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price)));
        var service = new GameService(factory, persistence, engine);
        mvc = MockMvcBuilders.standaloneSetup(new GameController(service)).setControllerAdvice(new GameExceptionHandler()).build();
    }

    private JsonNode load() throws Exception {
        return mapper.readTree(mvc.perform(get("/api/games/" + id)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void endTurnSelectionReadTradeAndStaleRetryRespectBoundaries() throws Exception {
        var initial = load();
        assertThat(initial.path("pendingAugments")).isEmpty();
        assertThat(initial.path("eventChain").path("news").size()).isEqualTo(18);
        assertThat(initial.path("eventChain").path("chains").size()).isEqualTo(8);
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2))
                .andExpect(jsonPath("$.pendingAugments.length()").value(3)).andExpect(jsonPath("$.canTrade").value(false));
        var next = load();
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MONTH_MISMATCH"));
        assertThat(load()).isEqualTo(next);
        mvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"1\",\"side\":\"buy\",\"quantity\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("AUGMENT_REQUIRED"));
        String choice = next.path("pendingAugments").get(0).path("id").asText();
        String body = mapper.writeValueAsString(java.util.Map.of("currentMonth", 2, "selectedAugmentId", choice));
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2)).andExpect(jsonPath("$.canTrade").value(true));
        var selected = load();
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_AUGMENT"));
        assertThat(load()).isEqualTo(selected);
        mvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"1\",\"side\":\"buy\",\"quantity\":1}"))
                .andExpect(status().isOk());
        assertThat(load().path("eventChain")).isEqualTo(next.path("eventChain"));
        verify(engine, times(1)).calculate(anyLong(), anyInt(), anyList());
    }

    @Test
    void failureDuringForcedSettlementDoesNotPublishPartialStateAndCanBeRetried() throws Exception {
        var state = entity.getProgress();
        var facts = new EventChainProgress(java.util.Map.of("n01", 1, "n02", 1, "n03", 1), List.of(), List.of(), null);
        entity.updateProgress(state.withTurnState(state.cash(), List.of(), List.of(), facts));
        var before = entity.getProgress();
        var calls = new AtomicInteger();
        when(engine.calculate(anyLong(), anyInt(), anyList())).thenAnswer(call -> {
            if (calls.incrementAndGet() == 2) throw new MonthException(MonthException.Reason.MARKET_ENGINE_UNAVAILABLE, "복구 월 결산 실패");
            return ((List<GameProgress.Asset>) call.getArgument(2)).stream().collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price));
        });
        var request = post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}");
        mvc.perform(request).andExpect(status().isServiceUnavailable());
        assertThat(entity.getProgress()).isEqualTo(before);
        mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(3));
        assertThat(entity.getProgress().eventChain().specialEventHistory()).hasSize(1);
    }
}
