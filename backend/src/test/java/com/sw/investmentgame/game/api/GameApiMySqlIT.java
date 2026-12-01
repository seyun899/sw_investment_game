package com.sw.investmentgame.game.api;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.net.InetSocketAddress;
import java.io.IOException;
import com.sun.net.httpserver.HttpServer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.game.domain.GameFactory;
import com.sw.investmentgame.game.domain.EventChainProgress;
import com.sw.investmentgame.game.domain.QuestEventCatalog;
import com.sw.investmentgame.game.domain.MarketEventCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("db")
@Testcontainers
@Import(GameApiMySqlIT.FixedSeedConfiguration.class)
class GameApiMySqlIT {

    private static final String APPLICATION_USER = "testapp";
    private static final ObjectMapper ENGINE_JSON = new ObjectMapper();
    private static final AtomicReference<String> ENGINE_MODE = new AtomicReference<>("ok");
    private static final AtomicInteger ENGINE_CALLS = new AtomicInteger();
    private static final AtomicReference<JsonNode> ENGINE_REQUEST = new AtomicReference<>();
    private static final java.util.concurrent.ExecutorService ENGINE_THREADS = Executors.newVirtualThreadPerTaskExecutor();
    private static final HttpServer ENGINE_SERVER = startEngineStub();

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("project_db")
            .withUsername("bootstrap")
            .withPassword("test-password")
            .withCopyFileToContainer(MountableFile.forClasspathResource("db/init.sql"),
                    "/docker-entrypoint-initdb.d/01-test.sql")
            .withCopyFileToContainer(MountableFile.forHostPath("../database/migrations/03_quests.sql"), "/docker-entrypoint-initdb.d/03-quests.sql")
            .withCopyFileToContainer(MountableFile.forHostPath("../database/migrations/04_game_history.sql"), "/docker-entrypoint-initdb.d/04-game-history.sql");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new java.security.SecureRandom().nextBytes(key);
        String testKey = java.util.Base64.getEncoder().encodeToString(key);
        registry.add("app.jwt.secret", () -> testKey);
        registry.add("DB_URL", MYSQL::getJdbcUrl);
        registry.add("DB_USERNAME", () -> APPLICATION_USER);
        registry.add("DB_PASSWORD", MYSQL::getPassword);
        registry.add("market-engine.base-url", () -> "http://127.0.0.1:" + ENGINE_SERVER.getAddress().getPort());
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetDatabase() throws SQLException {
        ENGINE_MODE.set("ok");
        ENGINE_CALLS.set(0);
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.execute("GRANT SELECT ON project_db.vw_quests TO 'testapp'@'%'");
            statement.execute("GRANT SELECT ON project_db.vw_quest_reward_events TO 'testapp'@'%'");
            statement.executeUpdate("DELETE FROM leaderboard");
            statement.executeUpdate("DELETE FROM games");
            statement.executeUpdate("DELETE FROM users");
            statement.executeUpdate("DELETE FROM assets");
            statement.executeUpdate("INSERT INTO assets (id, symbol, asset_name, category, initial_price) "
                    + "VALUES (1, 'TESTA', '테스트 에너지', '에너지', 10000), (2, 'TESTB', '테스트 ETF', 'ETF', 20000)");
        }
    }

    @Test
    void createsAndReloadsGameThroughRestrictedViews() throws Exception {
        var response = mockMvc.perform(post("/api/games"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.cash").value(10_000_000))
                .andExpect(jsonPath("$.initialCash").value(10_000_000))
                .andExpect(jsonPath("$.currentMonth").value(1))
                .andExpect(jsonPath("$.totalMonths").value(12))
                .andExpect(jsonPath("$.status").value("PLAYING"))
                .andExpect(jsonPath("$.assets.length()").value(2))
                .andExpect(jsonPath("$.assets[0].id").value("1"))
                .andExpect(jsonPath("$.assets[0].name").value("테스트 에너지"))
                .andExpect(jsonPath("$.assets[0].price").value(10000))
                .andExpect(jsonPath("$.positions").isEmpty())
                .andExpect(jsonPath("$.portfolio.cash").value(10_000_000))
                .andExpect(jsonPath("$.portfolio.totalAssets").value(10_000_000))
                .andExpect(jsonPath("$.portfolio.cashAllocation").value(100.0))
                .andExpect(jsonPath("$.portfolio.returnRate").value(0.0))
                .andExpect(jsonPath("$.portfolio.holdings").isArray())
                .andExpect(jsonPath("$.portfolio.holdings").isEmpty())
                .andExpect(jsonPath("$.trades").isEmpty())
                .andExpect(jsonPath("$.histories['1'][0].month").value(1))
                .andExpect(jsonPath("$.seed").doesNotExist())
                .andReturn().getResponse();
        String body = response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        JsonNode created = objectMapper.readTree(body);
        UUID id = UUID.fromString(created.get("gameId").asText());
        assertThat(response.getHeader("Location")).isEqualTo("/api/games/" + id);

        mockMvc.perform(get("/api/games/" + id))
                .andExpect(status().isOk())
                .andExpect(content().json(body));

        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement("SELECT seed, OCTET_LENGTH(id), "
                        + "JSON_EXTRACT(progress_data, '$.schemaVersion'), created_at FROM games WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(id));
            try (ResultSet row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getLong(1)).isEqualTo(Long.MIN_VALUE);
                assertThat(row.getInt(2)).isEqualTo(16);
                assertThat(row.getInt(3)).isEqualTo(1);
                assertThat(row.getTimestamp(4)).isNotNull();
            }
        }
    }

    @Test
    void usesServerValuesAndGeneratesSeparateGames() throws Exception {
        String first = mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cash\":999999999,\"seed\":1,\"currentMonth\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cash").value(10_000_000))
                .andExpect(jsonPath("$.currentMonth").value(1))
                .andExpect(jsonPath("$.seed").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/api/games"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(first).get("gameId")).isNotEqualTo(objectMapper.readTree(second).get("gameId"));
    }

    @Test
    void returnsNotFoundForUnknownGame() throws Exception {
        mockMvc.perform(get("/api/games/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void rejectsMalformedUuid() throws Exception {
        mockMvc.perform(get("/api/games/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GAME_ID"));
    }

    @Test
    void refusesToCreateGameWithoutAssetCatalog() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM assets");
        }
        mockMvc.perform(post("/api/games"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ASSET_CATALOG_UNAVAILABLE"));
        assertNoSavedGames();
    }

    @Test
    void refusesInvalidInitialPricesWithoutSavingGame() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET initial_price = 0 WHERE id = 1");
        }
        mockMvc.perform(post("/api/games"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ASSET_CATALOG_UNAVAILABLE"));
        assertNoSavedGames();
    }

    @Test
    void rejectsUnsupportedSavedStateVersion() throws Exception {
        String created = mockMvc.perform(post("/api/games")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(objectMapper.readTree(created).get("gameId").asText());
        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement("UPDATE games SET progress_data = "
                        + "JSON_SET(progress_data, '$.schemaVersion', 2) WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(id));
            statement.executeUpdate();
        }
        mockMvc.perform(get("/api/games/" + id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("GAME_STATE_INVALID"));
    }

    @Test
    void questCompletionAndOneTimeRewardSurviveSeparateDatabaseTransactions() throws Exception {
        String id = createGameId();
        long seed = java.util.stream.LongStream.range(0, 1000).filter(value -> MarketEventCatalog.choices(value, 2, java.util.List.of(),
                java.util.Set.of(QuestEventCatalog.PRIMARY_CAPITAL_QUEST)).stream().anyMatch(option -> option.id().equals("q01"))).findFirst().orElseThrow();
        try (var connection = rootConnection(); var statement = connection.prepareStatement(
                "UPDATE games SET seed = ?, progress_data = JSON_SET(progress_data, '$.cash', ?) WHERE id = ?")) {
            statement.setLong(1, seed);
            statement.setLong(2, 20_000_000L);
            statement.setBytes(3, uuidBytes(UUID.fromString(id)));
            assertThat(statement.executeUpdate()).isEqualTo(1);
        }
        var offered = objectMapper.readTree(mockMvc.perform(monthRequest(id, "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingAugments.length()").value(3))
                .andReturn().getResponse().getContentAsString());
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(offered);
        mockMvc.perform(monthRequest(id, "1")).andExpect(status().isConflict());
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(offered);
        acknowledgePendingSettlement(id);
        var selected = objectMapper.readTree(mockMvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentMonth\":2,\"selectedAugmentId\":\"q01\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activeAugments[0].normalEvent.questEvent").value(true))
                .andReturn().getResponse().getContentAsString());
        assertThat(selected.path("cash")).isEqualTo(offered.path("cash"));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(selected);
        var awarded = objectMapper.readTree(mockMvc.perform(monthRequest(id, "2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeAugments.length()").value(0)).andReturn().getResponse().getContentAsString());
        long expectedCash = 20_500_000;
        for (var turn : java.util.List.of(offered, awarded)) {
            for (var entry : turn.path("pendingSettlement").path("cashEntries")) {
                if (entry.path("title").asText().equals("관망 보너스")) expectedCash += entry.path("amount").asLong();
            }
        }
        for (var surprise : awarded.path("eventChain").path("surpriseHistory")) expectedCash += surprise.path("cashDelta").asLong();
        for (var special : awarded.path("eventChain").path("chains")) expectedCash += special.path("occurrence").path("cashDelta").asLong();
        assertThat(awarded.path("cash").asLong()).isEqualTo(expectedCash);
        finishGame(id);
        int occurrences = 0;
        for (var event : objectMapper.readTree(loadGame(id)).path("eventHistory")) if (event.path("eventId").asText().equals("q01")) occurrences++;
        assertThat(occurrences).isEqualTo(1);
    }

    @Test
    void applicationAccountCannotReadBaseTable() {
        assertThatThrownBy(() -> {
            try (Connection connection = DriverManager.getConnection(MYSQL.getJdbcUrl(), APPLICATION_USER, MYSQL.getPassword());
                    var statement = connection.createStatement()) {
                statement.executeQuery("SELECT * FROM games");
            }
        }).isInstanceOf(SQLException.class);
    }

    @Test
    void reportsDatabaseAccessFailureWithoutExposingSqlDetails() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.execute("REVOKE SELECT ON project_db.vw_assets FROM 'testapp'@'%'");
            try {
                mockMvc.perform(post("/api/games"))
                        .andExpect(status().isServiceUnavailable())
                        .andExpect(content().json("""
                                {"code":"DATABASE_UNAVAILABLE","message":"게임 저장소를 사용할 수 없습니다."}
                                """));
                assertNoSavedGames();
            } finally {
                statement.execute("GRANT SELECT ON project_db.vw_assets TO 'testapp'@'%'");
            }
        }
    }

    @Test
    void createsGameWithFrontendCatalogSeed() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM assets");
            applyCatalogSeed(connection);
            try (ResultSet row = statement.executeQuery(
                    "SELECT COUNT(*), COUNT(DISTINCT symbol), COUNT(DISTINCT category) FROM assets")) {
                row.next();
                assertThat(row.getInt(1)).isEqualTo(48);
                assertThat(row.getInt(2)).isEqualTo(48);
                assertThat(row.getInt(3)).isEqualTo(10);
            }
        }
        mockMvc.perform(post("/api/games"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assets.length()").value(48))
                .andExpect(jsonPath("$.assets[?(@.symbol == 'CSME')].name").value(contains("코스모 에너지")))
                .andExpect(jsonPath("$.assets[?(@.symbol == 'CSME')].price").value(contains(84200)))
                .andExpect(jsonPath("$.assets[?(@.symbol == 'GX100')].price").value(contains(10207)));
    }

    @Test
    void catalogSeedCanBeRepeatedWithoutOverwritingExistingData() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO assets "
                    + "(id, symbol, asset_name, category, initial_price, min_change_rate, max_change_rate) "
                    + "VALUES (501, 'CSME', 'DB에서 관리하는 종목', '에너지', 90000, -3, 5)");
            applyCatalogSeed(connection);
            applyCatalogSeed(connection);
            try (ResultSet row = statement.executeQuery("SELECT COUNT(*) FROM assets")) {
                row.next();
                assertThat(row.getInt(1)).isEqualTo(50);
            }
            try (ResultSet row = statement.executeQuery(
                    "SELECT id, asset_name, initial_price, min_change_rate, max_change_rate "
                            + "FROM assets WHERE symbol = 'CSME'")) {
                row.next();
                assertThat(row.getInt(1)).isEqualTo(501);
                assertThat(row.getString(2)).isEqualTo("DB에서 관리하는 종목");
                assertThat(row.getLong(3)).isEqualTo(90000);
                assertThat(row.getBigDecimal(4)).isEqualByComparingTo("-3");
                assertThat(row.getBigDecimal(5)).isEqualByComparingTo("5");
            }
        }
        mockMvc.perform(post("/api/games"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assets.length()").value(50))
                .andExpect(jsonPath("$.assets[?(@.symbol == 'CSME')].id").value(contains("501")))
                .andExpect(jsonPath("$.assets[?(@.symbol == 'CSME')].price").value(contains(90000)));
    }

    @Test
    void tradesAtServerPriceAndPersistsBuyPartialSellAndFullSell() throws Exception {
        String id = createGameId();
        mockMvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assetId":"1","side":"buy","quantity":2,"price":1,"cash":999999999}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cash").value(9980000))
                .andExpect(jsonPath("$.portfolio.holdingsValue").value(20_000))
                .andExpect(jsonPath("$.portfolio.totalAssets").value(10_000_000))
                .andExpect(jsonPath("$.portfolio.holdings[0].assetId").value("1"))
                .andExpect(jsonPath("$.positions['1'].quantity").value(2))
                .andExpect(jsonPath("$.positions['1'].averagePrice").value(10000))
                .andExpect(jsonPath("$.trades[0].price").value(10000))
                .andExpect(jsonPath("$.trades[0].totalAmount").value(20000));
        mockMvc.perform(tradeRequest(id, "1", "sell", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cash").value(9990000))
                .andExpect(jsonPath("$.positions['1'].quantity").value(1))
                .andExpect(jsonPath("$.positions['1'].averagePrice").value(10000));
        String finalState = mockMvc.perform(tradeRequest(id, "1", "sell", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cash").value(10000000))
                .andExpect(jsonPath("$.positions").isEmpty())
                .andExpect(jsonPath("$.trades.length()").value(3))
                .andExpect(jsonPath("$.trades[0].side").value("sell"))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(get("/api/games/" + id)).andExpect(content().json(finalState));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "1.0", "\"1\"", "true", "null", "2147483648"})
    void rejectsInvalidJsonQuantitiesWithoutChangingGame(String quantity) throws Exception {
        String id = createGameId();
        String before = loadGame(id);
        mockMvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetId\":\"1\",\"side\":\"buy\",\"quantity\":" + quantity + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRADE"));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
    }

    @ParameterizedTest
    @CsvSource({"1,buy,1001,409,INSUFFICIENT_CASH", "1,sell,1,409,INSUFFICIENT_HOLDINGS",
            "missing,buy,1,404,ASSET_NOT_FOUND", "1,BUY,1,400,INVALID_TRADE"})
    void rejectedTradeRollsBack(String asset, String side, int quantity, int code, String reason) throws Exception {
        String id = createGameId();
        String before = loadGame(id);
        mockMvc.perform(tradeRequest(id, asset, side, quantity)).andExpect(status().is(code))
                .andExpect(jsonPath("$.code").value(reason));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "{}", "{not-json}"})
    void rejectsMissingOrMalformedTradeBody(String body) throws Exception {
        String id = createGameId();
        mockMvc.perform(post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRADE"));
    }

    @Test
    void rejectsFinishedGameAndUnknownGame() throws Exception {
        String id = createGameId();
        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement("UPDATE games SET progress_data = "
                        + "JSON_SET(progress_data, '$.status', 'FINISHED') WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(UUID.fromString(id)));
            statement.executeUpdate();
        }
        String before = loadGame(id);
        mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GAME_FINISHED"));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
        mockMvc.perform(tradeRequest(UUID.randomUUID().toString(), "1", "buy", 1))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    @Test
    void tradingDoesNotChangeOtherGames() throws Exception {
        String first = createGameId();
        String second = createGameId();
        String before = loadGame(second);
        mockMvc.perform(tradeRequest(first, "1", "buy", 1)).andExpect(status().isOk());
        assertThat(objectMapper.readTree(loadGame(second))).isEqualTo(objectMapper.readTree(before));
    }

    @ParameterizedTest
    @ValueSource(strings = {"buy", "sell"})
    void concurrentTradesCannotOverspendOrSellSameHoldingTwice(String side) throws Exception {
        String id = createGameId();
        if (side.equals("sell")) {
            mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isOk());
        }
        int quantity = side.equals("buy") ? 600 : 1;
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Integer> trade = () -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return mockMvc.perform(tradeRequest(id, "1", side, quantity)).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(trade);
            var second = executor.submit(trade);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
        var result = mockMvc.perform(get("/api/games/" + id)).andExpect(status().isOk());
        if (side.equals("buy")) {
            result.andExpect(jsonPath("$.cash").value(4000000))
                    .andExpect(jsonPath("$.positions['1'].quantity").value(600))
                    .andExpect(jsonPath("$.trades.length()").value(1));
        } else {
            result.andExpect(jsonPath("$.cash").value(10000000))
                    .andExpect(jsonPath("$.positions").isEmpty())
                    .andExpect(jsonPath("$.trades.length()").value(2));
        }
    }

    @Test
    void roundTripsFractionalAveragePriceExactly() throws Exception {
        String id = createGameId();
        mockMvc.perform(tradeRequest(id, "1", "buy", 2)).andExpect(status().isOk());
        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement("UPDATE games SET progress_data = "
                        + "JSON_SET(progress_data, '$.assets[0].price', 15000) WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(UUID.fromString(id)));
            statement.executeUpdate();
        }
        String bought = mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.positions['1'].averagePrice").isNumber())
                .andReturn().getResponse().getContentAsString();
        var expected = java.math.BigDecimal.valueOf(35000)
                .divide(java.math.BigDecimal.valueOf(3), java.math.MathContext.DECIMAL128);
        var created = objectMapper.readValue(bought, GameResponse.class).positions().get("1").averagePrice();
        var restored = objectMapper.readValue(loadGame(id), GameResponse.class).positions().get("1").averagePrice();
        assertThat(created).isEqualByComparingTo(expected);
        assertThat(restored).isEqualByComparingTo(expected);
        String sold = mockMvc.perform(tradeRequest(id, "1", "sell", 1)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readValue(sold, GameResponse.class).positions().get("1").averagePrice())
                .isEqualByComparingTo(expected);
    }

    @Test
    void advancesMonthWithSnapshotBoundsAndPreservesPortfolio() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=10, max_change_rate=10 WHERE id=1");
            statement.executeUpdate("UPDATE assets SET min_change_rate=-2.5, max_change_rate=-2.5 WHERE id=2");
        }
        String id = createGameId();
        mockMvc.perform(tradeRequest(id, "1", "buy", 2)).andExpect(status().isOk());
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=20, max_change_rate=20 WHERE id=1");
        }
        String after = mockMvc.perform(monthRequest(id, "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2))
                .andExpect(jsonPath("$.cash").value(9980000))
                .andExpect(jsonPath("$.positions['1'].quantity").value(2))
                .andExpect(jsonPath("$.positions['1'].averagePrice").value(10000))
                .andExpect(jsonPath("$.assets[0].price").value(11055))
                .andExpect(jsonPath("$.portfolio.totalAssets").value(10_002_110))
                .andExpect(jsonPath("$.portfolio.returnRate").value(0.02))
                .andExpect(jsonPath("$.portfolio.holdingsProfit").value(2_110))
                .andExpect(jsonPath("$.portfolio.holdings[0].returnRate").value(10.55))
                .andExpect(jsonPath("$.assets[1].price").value(19500))
                .andExpect(jsonPath("$.assets[0].changeRate").value(10.55))
                .andExpect(jsonPath("$.assets[0].minChangeRate").doesNotExist())
                .andExpect(jsonPath("$.histories['1'].length()").value(2))
                .andReturn().getResponse().getContentAsString();
        assertThat(ENGINE_REQUEST.get().get("seed").longValue()).isEqualTo(Long.MIN_VALUE);
        assertThat(ENGINE_REQUEST.get().get("assets").get(0).get("minChangeRate").decimalValue()).isEqualByComparingTo("10");
        mockMvc.perform(monthRequest(id, "1")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MONTH_MISMATCH"));
        assertThat(ENGINE_CALLS.get()).isEqualTo(1);
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(after));
    }

    @Test
    void settlementsReachTwelveIncludingForcedMonthsAndSetEndTime() throws Exception {
        String id = createGameId();
        finishGame(id);
        mockMvc.perform(get("/api/games/" + id)).andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.histories['1'].length()").value(12));
        mockMvc.perform(monthRequest(id, "12")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GAME_FINISHED"));
        mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isConflict());
        assertThat(ENGINE_CALLS.get()).isEqualTo(11);
        try (Connection connection = rootConnection(); var statement = connection.prepareStatement("SELECT ended_at FROM games WHERE id=?")) {
            statement.setBytes(1, uuidBytes(UUID.fromString(id)));
            try (var row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getTimestamp(1)).isNotNull();
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "13", "1.0", "1.5", "\"1\"", "null", "true", "2147483648"})
    void rejectsInvalidMonthsWithoutEngineCall(String month) throws Exception {
        String id = createGameId();
        String before = loadGame(id);
        mockMvc.perform(monthRequest(id, month)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_MONTH"));
        assertThat(ENGINE_CALLS.get()).isZero();
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
    }

    @ParameterizedTest
    @ValueSource(strings = {"wrongMonth", "wrongVersion", "partial", "extra", "zero", "fractional", "tooLarge", "string"})
    void invalidEngineResponseLeavesGameUnchanged(String mode) throws Exception {
        String id = createGameId();
        String before = loadGame(id);
        ENGINE_MODE.set(mode);
        mockMvc.perform(monthRequest(id, "1")).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("INVALID_MARKET_RESPONSE"));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
    }

    @ParameterizedTest
    @ValueSource(strings = {"unavailable", "timeout", "malformed"})
    void failedEngineCallRollsBackAndCanBeRetried(String mode) throws Exception {
        String id = createGameId();
        String before = loadGame(id);
        ENGINE_MODE.set(mode);
        mockMvc.perform(monthRequest(id, "1")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("MARKET_ENGINE_UNAVAILABLE"));
        assertThat(objectMapper.readTree(loadGame(id))).isEqualTo(objectMapper.readTree(before));
        ENGINE_MODE.set("ok");
        mockMvc.perform(monthRequest(id, "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentMonth").value(2));
    }

    @Test
    void concurrentAdvanceForSameMonthExecutesOnlyOnce() throws Exception {
        String id = createGameId();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Integer> advance = () -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return mockMvc.perform(monthRequest(id, "1")).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(advance);
            var second = executor.submit(advance);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
        assertThat(ENGINE_CALLS.get()).isEqualTo(1);
        mockMvc.perform(get("/api/games/" + id)).andExpect(jsonPath("$.currentMonth").value(2))
                .andExpect(jsonPath("$.histories['1'].length()").value(2));
    }

    @Test
    void preservesFractionalMonthlyChangeRateAfterReload() throws Exception {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET initial_price=3, min_change_rate=33.33, max_change_rate=33.33 WHERE id=1");
        }
        String id = createGameId();
        String advanced = mockMvc.perform(monthRequest(id, "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.assets[0].changeRate").isNumber())
                .andReturn().getResponse().getContentAsString();
        var expected = java.math.BigDecimal.valueOf(100).divide(java.math.BigDecimal.valueOf(3), java.math.MathContext.DECIMAL128);
        assertThat(objectMapper.readValue(advanced, GameResponse.class).assets().getFirst().changeRate()).isEqualByComparingTo(expected);
        assertThat(objectMapper.readValue(loadGame(id), GameResponse.class).assets().getFirst().changeRate()).isEqualByComparingTo(expected);
    }

    @Test
    void readsLeaderboardBeforeAndAfterResultSubmissionsWithRestrictedPrivileges() throws Exception {
        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));

        String firstGame = createGameId();
        finishGame(firstGame);
        mockMvc.perform(resultRequest(firstGame, "{\"nickname\":\"첫번째\"}")).andExpect(status().isCreated());

        try (var connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=100, max_change_rate=100 WHERE id=1");
        }
        String secondGame = createGameId();
        mockMvc.perform(tradeRequest(secondGame, "1", "buy", 10)).andExpect(status().isOk());
        finishGame(secondGame);
        mockMvc.perform(resultRequest(secondGame, "{\"nickname\":\"두번째\"}")).andExpect(status().isCreated());

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].nickname").value("두번째"))
                .andExpect(jsonPath("$[0].totalAssets").value(objectMapper.readTree(loadGame(secondGame)).path("portfolio").path("totalAssets").intValue()))
                .andExpect(jsonPath("$[0].returnRate").value(objectMapper.readTree(loadGame(secondGame)).path("portfolio").path("returnRate").doubleValue()))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].nickname").value("첫번째"));
    }

    @Test
    void submitsServerValuationThroughInsertOnlyViewAndPreservesFirstNickname() throws Exception {
        try (var connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=100, max_change_rate=100 WHERE id=1");
        }
        String id = createGameId();
        mockMvc.perform(tradeRequest(id, "1", "buy", 10)).andExpect(status().isOk());
        finishGame(id);
        var finalState = objectMapper.readTree(loadGame(id));
        int expectedTotal = finalState.path("cash").intValue() + 10 * finalState.path("assets").get(0).path("price").intValue();
        double expectedReturn = BigDecimal.valueOf(expectedTotal - 10_000_000L).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(10_000_000), 2, java.math.RoundingMode.HALF_UP).doubleValue();
        String nickname = "🚀".repeat(49) + "별";
        String request = objectMapper.writeValueAsString(java.util.Map.of("nickname", "　" + nickname + " ",
                "totalAssets", 1, "returnRate", -100));
        mockMvc.perform(resultRequest(id, request)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.nickname").value(nickname))
                .andExpect(jsonPath("$.totalAssets").value(expectedTotal))
                .andExpect(jsonPath("$.returnRate").value(expectedReturn));
        mockMvc.perform(resultRequest(id, "{\"nickname\":\"교체\"}")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESULT_ALREADY_SUBMITTED"));

        try (var connection = rootConnection(); var statement = connection.prepareStatement(
                "SELECT player_name, final_price, annual_return FROM leaderboard WHERE game_id=UUID_TO_BIN(?)")) {
            statement.setString(1, id);
            try (var rows = statement.executeQuery()) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo(nickname);
                assertThat(rows.getInt(2)).isEqualTo(expectedTotal);
                assertThat(rows.getBigDecimal(3)).isEqualByComparingTo(BigDecimal.valueOf(expectedReturn));
                assertThat(rows.next()).isFalse();
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{}", "null", "{\"nickname\":null}", "{\"nickname\":5}",
            "{\"nickname\":\"　 \"}", "{\"nickname\":\"두\\n줄\"}"})
    void rejectsInvalidResultBody(String body) throws Exception {
        mockMvc.perform(resultRequest(createGameId(), body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_NICKNAME"));
    }

    @Test
    void rejectsTooLongNicknameAndUnfinishedOrMissingGame() throws Exception {
        String id = createGameId();
        mockMvc.perform(resultRequest(id, "{\"nickname\":\"" + "별".repeat(51) + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_NICKNAME"));
        String body = "{\"nickname\":\"투자자\"}";
        mockMvc.perform(resultRequest(id, body)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FINISHED"));
        mockMvc.perform(resultRequest(UUID.randomUUID().toString(), body)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
        assertThat(resultCount()).isZero();
    }

    @Test
    void refusesScoreOutsideLeaderboardIntRangeWithoutSaving() throws Exception {
        try (var connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=100, max_change_rate=100 WHERE id=1");
        }
        String id = createGameId();
        mockMvc.perform(tradeRequest(id, "1", "buy", 1_000)).andExpect(status().isOk());
        finishGame(id);
        mockMvc.perform(resultRequest(id, "{\"nickname\":\"투자자\"}")).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RESULT_OUT_OF_RANGE"));
        assertThat(resultCount()).isZero();
    }

    @Test
    void simultaneousSubmissionsCreateOneResult() throws Exception {
        String id = createGameId();
        finishGame(id);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            java.util.concurrent.Callable<Integer> submit = () -> {
                ready.countDown();
                assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
                return mockMvc.perform(resultRequest(id, "{\"nickname\":\"투자자\"}")).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(submit);
            var second = executor.submit(submit);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
        assertThat(resultCount()).isOne();
    }

    private static int resultCount() throws SQLException {
        try (var connection = rootConnection(); var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT COUNT(*) FROM leaderboard")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private void finishGame(String id) throws Exception {
        while (true) {
            acknowledgePendingSettlement(id);
            var state = objectMapper.readTree(loadGame(id));
            if (state.path("status").asText().equals("FINISHED")) return;
            if (!state.path("pendingAugments").isEmpty()) {
                JsonNode choice = null;
                for (var option : state.path("pendingAugments")) {
                    if (!option.path("effectType").asText().equals("CASH_BONUS")) { choice = option; break; }
                }
                mockMvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("currentMonth", state.path("currentMonth").asInt(),
                                "selectedAugmentId", choice.path("id").asText())))).andExpect(status().isOk());
            }
            mockMvc.perform(monthRequest(id, state.path("currentMonth").asText())).andExpect(status().isOk());
        }
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder resultRequest(String id, String body) {
        return post("/api/games/" + id + "/result").contentType(MediaType.APPLICATION_JSON)
                .characterEncoding(StandardCharsets.UTF_8).content(body);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder monthRequest(String id, String month) {
        return post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentMonth\":" + month + ",\"seed\":0,\"prices\":{\"1\":1}}");
    }

    private static HttpServer startEngineStub() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(ENGINE_THREADS);
            server.createContext("/api/market/months", exchange -> {
                try (exchange) {
                    JsonNode input = ENGINE_JSON.readTree(exchange.getRequestBody());
                    ENGINE_REQUEST.set(input);
                    ENGINE_CALLS.incrementAndGet();
                    String mode = ENGINE_MODE.get();
                    if (mode.equals("timeout")) {
                        try { Thread.sleep(4000); } catch (InterruptedException exception) { Thread.currentThread().interrupt(); }
                    }
                    var prices = ENGINE_JSON.createObjectNode();
                    for (JsonNode asset : input.get("assets")) {
                        long price = asset.get("previousPrice").longValue();
                        var factor = java.math.BigDecimal.ONE.add(asset.get("minChangeRate").decimalValue().movePointLeft(2));
                        prices.put(asset.get("assetId").asText(), java.math.BigDecimal.valueOf(price).multiply(factor)
                                .setScale(0, java.math.RoundingMode.HALF_UP).max(java.math.BigDecimal.ONE).longValueExact());
                    }
                    switch (mode) {
                        case "partial" -> prices.remove("1");
                        case "extra" -> prices.put("extra", 100);
                        case "zero" -> prices.put("1", 0);
                        case "fractional" -> prices.put("1", 1.5);
                        case "tooLarge" -> prices.put("1", new java.math.BigInteger("9223372036854775808"));
                        case "string" -> prices.put("1", "10000");
                    }
                    var output = ENGINE_JSON.createObjectNode();
                    output.put("algorithmVersion", mode.equals("wrongVersion") ? 2 : 1);
                    output.put("month", input.get("month").intValue() + (mode.equals("wrongMonth") ? 1 : 0));
                    output.set("prices", prices);
                    byte[] body = mode.equals("malformed") ? new byte[]{'{'} : ENGINE_JSON.writeValueAsBytes(output);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(mode.equals("unavailable") ? 503 : 200, body.length);
                    exchange.getResponseBody().write(body);
                } catch (IOException ignored) {
                    // The timeout test intentionally closes the client connection before this stub replies.
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @AfterAll
    static void stopEngineStub() {
        ENGINE_SERVER.stop(0);
        ENGINE_THREADS.shutdownNow();
    }

    @Test
    void memberCanLoginAndOnlyTheOwnerCanReadOrChangeTheirGame() throws Exception {
        String registration = """
                {"username":"member01","password":"example-pass-123","playerName":"별빛"}
                """;
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isOk()).andExpect(jsonPath("$.playerName").value("별빛"));
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"member01\",\"password\":\"wrong\"}")).andExpect(status().isUnauthorized());
        var login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isOk()).andReturn().getResponse();
        String owner = "Bearer " + objectMapper.readTree(login.getContentAsByteArray()).get("accessToken").asText();
        var other = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registration.replace("member01", "member02"))).andExpect(status().isOk()).andReturn().getResponse();
        String stranger = "Bearer " + objectMapper.readTree(other.getContentAsByteArray()).get("accessToken").asText();
        var game = mockMvc.perform(post("/api/games").header("Authorization", owner))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String id = objectMapper.readTree(game.getContentAsByteArray()).get("gameId").asText();
        mockMvc.perform(get("/api/games/" + id)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/games/" + id).header("Authorization", stranger)).andExpect(status().isForbidden());
        mockMvc.perform(monthRequest(id, "1").header("Authorization", stranger)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/games/" + id + "/settlements/missing/ack").header("Authorization", stranger))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/games/" + id + "/danta/cancel").header("Authorization", stranger))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/games/" + id).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(1));
        mockMvc.perform(monthRequest(id, "1").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2));
    }

    @Test
    void tracksPricesSnapshotsAndSelectedEventsPerGameAndMonth() throws Exception {
        String first = createGameId();
        String second = createGameId();
        for (String id : java.util.List.of(first, second)) {
            mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isOk());
            var body = mockMvc.perform(monthRequest(id, "1")).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            var state = objectMapper.readTree(body);
            acknowledgePendingSettlement(id);
            String choice = state.path("pendingAugments").get(0).path("id").asText();
            mockMvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(java.util.Map.of("currentMonth", 2, "selectedAugmentId", choice))))
                    .andExpect(status().isOk());
            mockMvc.perform(monthRequest(id, "1")).andExpect(status().isConflict());
            try (var connection = rootConnection(); var query = connection.prepareStatement("""
                    SELECT p.current_price, h.previous_price, h.current_price, s.total_assets, e.event_id,
                        (SELECT COUNT(*) FROM game_price_history WHERE game_id=p.game_id AND asset_id=1) AS months
                    FROM game_asset_prices p
                    JOIN game_price_history h ON h.game_id=p.game_id AND h.asset_id=p.asset_id AND h.month=2
                    JOIN monthly_snapshots s ON s.game_id=p.game_id AND s.month=h.month
                    JOIN game_event_logs e ON e.game_id=p.game_id AND e.month=h.month AND e.event_type='NORMAL'
                    WHERE p.game_id=UUID_TO_BIN(?) AND p.asset_id=1
                    """)) {
                query.setString(1, id);
                try (var row = query.executeQuery()) {
                    assertThat(row.next()).isTrue();
                    long price = state.path("assets").get(0).path("price").asLong();
                    assertThat(row.getLong(1)).isEqualTo(price);
                    assertThat(row.getLong(2)).isEqualTo(10000);
                    assertThat(row.getLong(3)).isEqualTo(price);
                    assertThat(row.getLong(4)).isEqualTo(state.path("portfolio").path("totalAssets").asLong());
                    assertThat(row.getString(5)).isEqualTo(choice);
                    assertThat(row.getInt(6)).isEqualTo(2);
                    assertThat(row.next()).isFalse();
                }
            }
        }
    }

    private String createGameId() throws Exception {
        String body = mockMvc.perform(post("/api/games")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("gameId").asText();
    }

    private String loadGame(String id) throws Exception {
        return mockMvc.perform(get("/api/games/" + id)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private void acknowledgePendingSettlement(String id) throws Exception {
        var state = objectMapper.readTree(loadGame(id));
        if (!state.path("pendingSettlement").isNull() && state.path("pendingSettlement").hasNonNull("id")) {
            String reportId = state.path("pendingSettlement").path("id").asText();
            mockMvc.perform(post("/api/games/" + id + "/settlements/" + reportId + "/ack"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.pendingSettlement").isEmpty());
        }
    }

    @Test
    void persistsSettlementBlocksActionsUntilAcknowledgedAndAcknowledgesIdempotently() throws Exception {
        String id = createGameId();
        mockMvc.perform(get("/api/games/" + id)).andExpect(jsonPath("$.pendingSettlement").isEmpty());
        mockMvc.perform(tradeRequest(id, "1", "buy", 2)).andExpect(status().isOk());
        String body = mockMvc.perform(monthRequest(id, "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingSettlement.fromMonth").value(1))
                .andExpect(jsonPath("$.pendingSettlement.toMonth").value(2))
                .andExpect(jsonPath("$.pendingSettlement.partial").value(false))
                .andReturn().getResponse().getContentAsString();
        var report = objectMapper.readTree(body).get("pendingSettlement");
        assertThat(objectMapper.readTree(loadGame(id)).get("pendingSettlement")).isEqualTo(report);
        var parsed = objectMapper.treeToValue(report, com.sw.investmentgame.game.domain.MonthlySettlement.Report.class);
        assertThat(parsed.stockProfit().add(parsed.dantaProfit()).add(parsed.cashChange()))
                .isEqualByComparingTo(parsed.totalChange());
        mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SETTLEMENT_PENDING"));
        mockMvc.perform(post("/api/games/" + id + "/danta/start").contentType(MediaType.APPLICATION_JSON)
                .content("{\"assetId\":\"1\",\"budget\":100000,\"quantity\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SETTLEMENT_PENDING"));
        mockMvc.perform(post("/api/games/" + id + "/months/next").contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentMonth\":2}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SETTLEMENT_PENDING"));
        mockMvc.perform(post("/api/games/" + id + "/settlements/missing/ack")).andExpect(status().isNotFound());
        String reportId = report.get("id").asText();
        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(post("/api/games/" + id + "/settlements/" + reportId + "/ack"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.pendingSettlement").isEmpty());
        }
        String card = objectMapper.readTree(body).path("pendingAugments").get(0).path("id").asText();
        mockMvc.perform(post("/api/games/" + id + "/augments/select").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(java.util.Map.of("currentMonth", 2, "selectedAugmentId", card))))
                .andExpect(status().isOk());
        mockMvc.perform(tradeRequest(id, "1", "buy", 1)).andExpect(status().isOk());
        assertThat(objectMapper.readTree(loadGame(id)).get("pendingSettlement").isNull()).isTrue();
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder tradeRequest(
            String id, String asset, String side, int quantity) {
        return post("/api/games/" + id + "/trades").contentType(MediaType.APPLICATION_JSON)
                .content("{\"assetId\":\"%s\",\"side\":\"%s\",\"quantity\":%d}".formatted(asset, side, quantity));
    }

    private static void applyCatalogSeed(Connection connection) {
        ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/manual/seed-assets.sql"));
    }

    private void assertNoSavedGames() throws SQLException {
        try (Connection connection = rootConnection(); var statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM games")) {
            rows.next();
            assertThat(rows.getInt(1)).isZero();
        }
    }

    private static Connection rootConnection() throws SQLException {
        return DriverManager.getConnection(MYSQL.getJdbcUrl(), "root", MYSQL.getPassword());
    }

    private static byte[] uuidBytes(UUID id) {
        return java.nio.ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }

    @TestConfiguration
    static class FixedSeedConfiguration {
        @Bean
        @Primary
        GameFactory fixedSeedGameFactory() {
            return new GameFactory(UUID::randomUUID, () -> Long.MIN_VALUE);
        }
    }
}
