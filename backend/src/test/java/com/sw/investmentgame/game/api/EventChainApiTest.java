package com.sw.investmentgame.game.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.common.security.CurrentUser;
import com.sw.investmentgame.auth.application.UserService;
import com.sw.investmentgame.game.application.GameService;
import com.sw.investmentgame.game.application.MarketEngine;
import com.sw.investmentgame.game.application.QuestCompletionSource;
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
        doAnswer(call -> ((List<GameProgress.Asset>) call.getArgument(2))
                .stream().collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price)))
                .when(engine).calculate(anyLong(), anyInt(), anyList());
        var service = new GameService(factory, persistence, engine, List.of(), new CurrentUser(), mock(UserService.class), new com.sw.investmentgame.game.application.QuestService(mock(com.sw.investmentgame.game.persistence.QuestPersistence.class), new com.sw.investmentgame.game.application.QuestConditionFactory()));
        mvc = MockMvcBuilders.standaloneSetup(new GameController(service)).setControllerAdvice(new GameExceptionHandler()).build();
    }

    private JsonNode load() throws Exception {
        return mapper.readTree(mvc.perform(get("/api/games/" + id)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private void acknowledgeSettlement() throws Exception {
        String report = load().path("pendingSettlement").path("id").asText();
        mvc.perform(post("/api/games/" + id + "/settlements/" + report + "/ack")).andExpect(status().isOk());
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
        assertThat(next.path("eventHistory")).isEmpty();
        assertThat(next.path("pendingAugments").get(0).path("effectType").asText()).isEqualTo("NORMAL_EVENT");
        assertThat(next.path("pendingAugments").get(0).path("normalEvent").path("effects")).isNotEmpty();
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MONTH_MISMATCH"));
        assertThat(load()).isEqualTo(next);
        acknowledgeSettlement();
        mvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"1\",\"side\":\"buy\",\"quantity\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("AUGMENT_REQUIRED"));
        String choice = next.path("pendingAugments").get(0).path("id").asText();
        String body = mapper.writeValueAsString(java.util.Map.of("currentMonth", 2, "selectedAugmentId", choice));
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2)).andExpect(jsonPath("$.canTrade").value(true));
        var selected = load();
        assertThat(selected.path("eventHistory").size()).isEqualTo(1);
        assertThat(selected.path("eventHistory").get(0).path("eventId").asText()).isEqualTo(choice);
        assertThat(selected.path("marketEvent").path("eventId").asText()).isEqualTo(choice);
        assertThat(selected.path("histories")).isEqualTo(next.path("histories"));
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_AUGMENT"));
        assertThat(load()).isEqualTo(selected);
        mvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON).content("{\"assetId\":\"1\",\"side\":\"buy\",\"quantity\":1}"))
                .andExpect(status().isOk());
        assertThat(load().path("eventChain")).isEqualTo(next.path("eventChain"));
        verify(engine, times(1)).calculate(anyLong(), anyInt(), anyList());
    }

    @Test
    void savedLegacyPendingChoicesAreTheSameOnReadAndSelectionWithoutChangingEarnedEffects() throws Exception {
        var initial = entity.getProgress();
        var month2 = GameMonthly.advance(initial, 1, java.util.Map.of("1", 10000L));
        var old = new AugmentOption("aug-seed-grant", "예전 선택지", "", AugmentOption.EffectType.CASH_BONUS, null, new BigDecimal("500000"), 0);
        var earned = new ActiveAugment("earned", "기존 선택", "", AugmentOption.EffectType.ALL_RATE_BONUS, null, new BigDecimal("0.01"), 2);
        entity.updateProgress(month2.withTurnState(month2.cash(), List.of(old), List.of(earned), month2.eventChain()));
        var offered = load();
        assertThat(load()).isEqualTo(offered);
        assertThat(entity.getProgress().pendingAugments()).containsExactly(old);
        String chosen = offered.path("pendingAugments").get(0).path("id").asText();
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(java.util.Map.of("currentMonth", 2, "selectedAugmentId", chosen))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pendingAugments.length()").value(0));
        assertThat(entity.getProgress().activeAugments()).contains(earned).hasSize(2);
        assertThat(entity.getProgress().eventHistory().getFirst().eventId()).isEqualTo(chosen);
        assertThat(entity.getProgress().cash()).isEqualTo(month2.cash());
        verifyNoInteractions(engine);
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

    @Test
    void optionalQuestAdapterUnlocksEventsUnderTheGameLockAndFailedSettlementPublishesNothing() throws Exception {
        long seed = java.util.stream.LongStream.range(0, 1000).filter(value -> MarketEventCatalog.choices(value, 2, List.of(),
                java.util.Set.of(QuestEventCatalog.PRIMARY_CAPITAL_QUEST)).stream().anyMatch(option -> option.id().equals("q01"))).findFirst().orElseThrow();
        entity = new GameEntity(id, seed, entity.getProgress());
        when(persistence.findForUpdate(id)).thenReturn(Optional.of(entity));
        when(persistence.find(id)).thenReturn(Optional.of(entity));
        var source = mock(QuestCompletionSource.class);
        when(source.completedQuestIds(eq(id), any())).thenReturn(java.util.Set.of(QuestEventCatalog.PRIMARY_CAPITAL_QUEST));
        var service = new GameService(new GameFactory(UUID::randomUUID, () -> seed), persistence, engine, List.of(source), new CurrentUser(), mock(UserService.class), new com.sw.investmentgame.game.application.QuestService(mock(com.sw.investmentgame.game.persistence.QuestPersistence.class), new com.sw.investmentgame.game.application.QuestConditionFactory()));
        mvc = MockMvcBuilders.standaloneSetup(new GameController(service)).setControllerAdvice(new GameExceptionHandler()).build();
        assertThat(load().path("pendingAugments")).isEmpty();
        verifyNoInteractions(source);
        var before = entity.getProgress();
        when(engine.calculate(anyLong(), anyInt(), anyList())).thenThrow(new MonthException(MonthException.Reason.MARKET_ENGINE_UNAVAILABLE, "test"));
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isServiceUnavailable());
        assertThat(entity.getProgress()).isSameAs(before);
        doAnswer(call -> ((List<GameProgress.Asset>) call.getArgument(2))
                .stream().collect(Collectors.toMap(GameProgress.Asset::id, GameProgress.Asset::price)))
                .when(engine).calculate(anyLong(), anyInt(), anyList());
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pendingAugments.length()").value(3));
        assertThat(entity.getProgress().pendingAugments()).anyMatch(option -> option.id().equals("q01") && option.normalEvent().questEvent());
        assertThat(entity.getProgress().eventHistory()).isEmpty();
        var offered = entity.getProgress();
        mvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON).content("{\"currentMonth\":1}"))
                .andExpect(status().isConflict());
        assertThat(entity.getProgress()).isSameAs(offered);
        acknowledgeSettlement();
        mvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentMonth\":2,\"selectedAugmentId\":\"q01\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activeAugments[0].normalEvent.questEvent").value(true))
                .andExpect(jsonPath("$.activeAugments[0].normalEvent.cashDelta").value(500000));
        assertThat(entity.getProgress().cash()).isEqualTo(offered.cash());
        assertThat(load().path("marketEvent").path("eventId").asText()).isEqualTo("q01");
    }
}
