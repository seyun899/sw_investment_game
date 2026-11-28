package com.sw.investmentgame.game.api;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.net.InetSocketAddress;
import java.io.IOException;
import java.time.Instant;
import com.sun.net.httpserver.HttpServer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.game.domain.GameFactory;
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
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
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
                    "/docker-entrypoint-initdb.d/01-test.sql");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", MYSQL::getJdbcUrl);
        registry.add("DB_USERNAME", () -> APPLICATION_USER);
        registry.add("DB_PASSWORD", MYSQL::getPassword);
        registry.add("market-engine.base-url", () -> "http://127.0.0.1:" + ENGINE_SERVER.getAddress().getPort());
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    // 수정 - 김세훈
    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void resetDatabase() throws SQLException {
        ENGINE_MODE.set("ok");
        ENGINE_CALLS.set(0);
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM leaderboard");
            statement.executeUpdate("DELETE FROM games");
            statement.executeUpdate("DELETE FROM assets");
            statement.executeUpdate("INSERT INTO assets (id, symbol, asset_name, category, initial_price) "
                    + "VALUES (1, 'TESTA', '테스트 에너지', '에너지', 10000), (2, 'TESTB', '테스트 ETF', 'ETF', 20000)");

            // DB에 quests테스트용 데이터 삽입
            statement.executeUpdate("DELETE FROM quest_reward_events");
            statement.executeUpdate("DELETE FROM quests");

            statement.executeUpdate("""
                    INSERT INTO quests (id, quest_name, quest_description, condition_type, target_value)
                    VALUES (1, '테스트 퀘스트', '테스트용 퀘스트입니다.', 'ASSET_VALUE', 10000000)
                    """);

            statement.executeUpdate("""
                    INSERT INTO quest_reward_events (quest_id, event_id)
                    VALUES (1, 'alien-visit'), (1, 'general-ai')
                    """);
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
                var statement = connection.prepareStatement(
                        "SELECT seed, OCTET_LENGTH(id), "
                                + "JSON_EXTRACT(progress_data, '$.schemaVersion'), "
                                + "JSON_EXTRACT(progress_data, '$.quests[0].rewardEventIds'), "
                                + "created_at FROM games WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(id));
            try (ResultSet row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getLong(1)).isEqualTo(Long.MIN_VALUE);
                assertThat(row.getInt(2)).isEqualTo(16);
                assertThat(row.getInt(3)).isEqualTo(1);

                JsonNode rewardEventIds = objectMapper.readTree(row.getString(4));
                assertThat(rewardEventIds.isArray()).isTrue();
                assertThat(rewardEventIds.size()).isEqualTo(2);
                assertThat(rewardEventIds.toString())
                        .contains("alien-visit", "general-ai");

                assertThat(row.getTimestamp(5)).isNotNull();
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
                // 수정 - 김세훈
                .andExpect(jsonPath("$.quests").isArray())
                .andExpect(jsonPath("$.quests").isNotEmpty())
                //-------------
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/api/games"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(first).get("gameId")).isNotEqualTo(objectMapper.readTree(second).get("gameId"));
        // 수정 - 김세훈
        String gameId = objectMapper.readTree(first).get("gameId").asText();

        String reloaded = mockMvc.perform(get("/api/games/" + gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quests").isArray())
                .andExpect(jsonPath("$.quests").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(reloaded).get("quests"))
                .isEqualTo(objectMapper.readTree(first).get("quests"));
        //-----------------
    }

    @Test
    void returnsNotFoundForUnknownGame() throws Exception {
        mockMvc.perform(get("/api/games/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FOUND"));
    }

    // 수정 - 김세훈
    @Test
    void enforcesGameOwnershipForMembersAndGuests() throws Exception {
        // 회원 A와 회원 B 생성 및 JWT 발급
        TestUser userA = registerTestUser("playerA");
        TestUser userB = registerTestUser("playerB");

        // 회원 A가 게임 생성
        String memberGame = createGameId(userA.accessToken());

        // DB에 회원 A의 ID가 정상적으로 저장됐는지 확인
        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement(
                        "SELECT user_id FROM games WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(UUID.fromString(memberGame)));

            try (ResultSet row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getInt("user_id")).isEqualTo(userA.userId());
            }
        }

        // 회원 A는 자신의 게임에 접근 가능
        mockMvc.perform(get("/api/games/" + memberGame)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isOk());
        
        // 회원 B는 회원 A의 게임에 접근 불가
        mockMvc.perform(get("/api/games/" + memberGame)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 게스트도 회원 A의 게임에 접근 불가
        mockMvc.perform(get("/api/games/" + memberGame))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 게스트 게임 생성
        String guestGame = createGameId();

        // 게스트 게임은 user_id가 NULL
        try (Connection connection = rootConnection();
                var statement = connection.prepareStatement(
                        "SELECT user_id FROM games WHERE id = ?")) {
            statement.setBytes(1, uuidBytes(UUID.fromString(guestGame)));

            try (ResultSet row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getObject("user_id")).isNull();
            }
        }

        // 게스트는 자신의 게임에 접근 가능
        mockMvc.perform(get("/api/games/" + guestGame))
                .andExpect(status().isOk());

        // 회원 A는 게스트 게임에 접근 불가
        mockMvc.perform(get("/api/games/" + guestGame)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));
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

        // 수정 - 김세훈
        mockMvc.perform(get("/api/games/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quests[0].questId").value(1))
                .andExpect(jsonPath("$.quests[0].completed").value(false));

        mockMvc.perform(tradeRequest(id, "1", "buy", 2)).andExpect(status().isOk());
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE assets SET min_change_rate=20, max_change_rate=20 WHERE id=1");
        }
        String after = mockMvc.perform(monthRequest(id, "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentMonth").value(2))
                .andExpect(jsonPath("$.cash").value(9980000))
                .andExpect(jsonPath("$.positions['1'].quantity").value(2))
                .andExpect(jsonPath("$.positions['1'].averagePrice").value(10000))
                .andExpect(jsonPath("$.assets[0].price").value(11000))
                .andExpect(jsonPath("$.portfolio.totalAssets").value(10_002_000))
                .andExpect(jsonPath("$.quests[0].completed").value(true))
                .andExpect(jsonPath("$.portfolio.returnRate").value(0.02))
                .andExpect(jsonPath("$.portfolio.holdingsProfit").value(2_000))
                .andExpect(jsonPath("$.portfolio.holdings[0].returnRate").value(10.0))
                .andExpect(jsonPath("$.assets[1].price").value(19500))
                .andExpect(jsonPath("$.assets[0].changeRate").value(10))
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
    void exactlyElevenAdvancesFinishGameAndSetEndTime() throws Exception {
        String id = createGameId();
        for (int month = 1; month <= 11; month++) {
            mockMvc.perform(monthRequest(id, Integer.toString(month))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.currentMonth").value(month + 1));
        }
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
                .andExpect(jsonPath("$[0].totalAssets").value(214_700_000))
                .andExpect(jsonPath("$[0].returnRate").value(2047.0))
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
        String nickname = "🚀".repeat(49) + "별";
        String request = objectMapper.writeValueAsString(java.util.Map.of("nickname", "　" + nickname + " ",
                "totalAssets", 1, "returnRate", -100));
        mockMvc.perform(resultRequest(id, request)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.nickname").value(nickname))
                .andExpect(jsonPath("$.totalAssets").value(214_700_000))
                .andExpect(jsonPath("$.returnRate").value(2047.0));
        mockMvc.perform(resultRequest(id, "{\"nickname\":\"교체\"}")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESULT_ALREADY_SUBMITTED"));

        try (var connection = rootConnection(); var statement = connection.prepareStatement(
                "SELECT player_name, final_price, annual_return FROM leaderboard WHERE game_id=UUID_TO_BIN(?)")) {
            statement.setString(1, id);
            try (var rows = statement.executeQuery()) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString(1)).isEqualTo(nickname);
                assertThat(rows.getInt(2)).isEqualTo(214_700_000);
                assertThat(rows.getBigDecimal(3)).isEqualByComparingTo("2047.00");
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

    // 수정 - 김세훈
    @Test
    void enforcesOwnershipForTradeMonthAdvanceAndResultSubmission() throws Exception {
        TestUser userA = registerTestUser("owner");
        TestUser userB = registerTestUser("other");

        String tradeGame = createGameId(userA.accessToken());
        String monthGame = createGameId(userA.accessToken());
        String resultGame = createGameId(userA.accessToken());

        // 1. 거래 API 소유권 검증

        // 소유자는 거래 가능
        mockMvc.perform(tradeRequest(tradeGame, "1", "buy", 1)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isOk());

        // 다른 회원은 거래 불가
        mockMvc.perform(tradeRequest(tradeGame, "1", "buy", 1)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 게스트는 거래 불가
        mockMvc.perform(tradeRequest(tradeGame, "1", "buy", 1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));


        // 2. 월 진행 API 소유권 검증

        // 소유자는 월 진행 가능
        mockMvc.perform(monthRequest(monthGame, "1")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentMonth").value(2));

        // 다른 회원은 월 진행 불가
        mockMvc.perform(monthRequest(monthGame, "1")
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 게스트는 월 진행 불가
        mockMvc.perform(monthRequest(monthGame, "1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 소유자의 월 진행 요청만 시장 엔진에 전달되어야 함
        assertThat(ENGINE_CALLS.get()).isEqualTo(1);


        // 3. 결과 제출 API 소유권 검증

        String resultBody = """
                {"nickname":"테스트 플레이어"}
                """;

        // 소유자는 게임이 아직 끝나지 않았으므로 GAME_NOT_FINISHED
        // 즉, 소유권 검증을 통과하고 게임 상태 검증까지 도달한 것
        mockMvc.perform(resultRequest(resultGame, resultBody)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GAME_NOT_FINISHED"));

        // 다른 회원은 결과 제출 불가
        mockMvc.perform(resultRequest(resultGame, resultBody)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 게스트는 결과 제출 불가
        mockMvc.perform(resultRequest(resultGame, resultBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GAME_ACCESS_DENIED"));

        // 결과가 저장되지 않았는지 확인
        assertThat(resultCount()).isZero();
    }

    // 수정 - 김세훈
    @Test
    void usesAuthenticatedPlayerNameForMemberResultSubmission() throws Exception {
        TestUser user = registerTestUser("member");

        try (var connection = rootConnection();
                var statement = connection.prepareStatement(
                        "UPDATE users SET player_name = ? WHERE id = ?")) {
            statement.setString(1, "실제 플레이어");
            statement.setInt(2, user.userId());
            statement.executeUpdate();
        }

        String id = createGameId(user.accessToken());
        finishGame(id);

        // 회원은 nickname 없이 결과 제출 가능
        mockMvc.perform(resultRequest(id, "{\"nickname\":\"관리자\"}")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nickname").value("실제 플레이어"));

        // DB에도 서버의 player_name이 저장되어야 함
        try (var connection = rootConnection();
                var statement = connection.prepareStatement(
                        "SELECT player_name FROM leaderboard WHERE game_id = UUID_TO_BIN(?)")) {
            statement.setString(1, id);

            try (var row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString("player_name")).isEqualTo("실제 플레이어");
            }
        }
    }

    // 수정 - 김세훈
    @Test
    void registersUserAndStoresBCryptPassword() throws Exception {
        String username = "auth-" + UUID.randomUUID().toString().replace("-", "");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username,
                                "password", "test-password-123",
                                "playerName", "테스트 플레이어"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.playerName").value("테스트 플레이어"))
                .andExpect(jsonPath("$.userId").isNumber());

        try (var connection = rootConnection();
                var statement = connection.prepareStatement(
                        "SELECT password FROM users WHERE username = ?")) {

            statement.setString(1, username);

            try (var row = statement.executeQuery()) {
                assertThat(row.next()).isTrue();

                String passwordHash = row.getString("password");

                assertThat(passwordHash).startsWith("$2");
                assertThat(passwordHash).isNotEqualTo("test-password-123");
            }
        }
    }

    // 수정 - 김세훈
    @Test
    void rejectsDuplicateUsername() throws Exception {
        String username = "duplicate-" + UUID.randomUUID().toString().replace("-", "");

        String requestBody = objectMapper.writeValueAsString(java.util.Map.of(
                "username", username,
                "password", "test-password-123",
                "playerName", "테스트 플레이어"
        ));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 수정 - 김세훈
    @Test
    void logsInWithValidCredentialsAndRejectsInvalidPassword() throws Exception {
        String username = "login-" + UUID.randomUUID().toString().replace("-", "");
        String password = "test-password-123";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username,
                                "password", password,
                                "playerName", "로그인 테스트"
                        ))))
                .andExpect(status().isOk());

        // 정상 로그인
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.playerName").value("로그인 테스트"));

        // 잘못된 비밀번호
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username,
                                "password", "wrong-password"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    // 수정 - 김세훈
    @Test
    void rejectsInvalidRegistrationRequests() throws Exception {
        // 아이디가 너무 짧은 경우
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "abc",
                                    "password": "test-password-123",
                                    "playerName": "테스트"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 비밀번호가 너무 짧은 경우
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "testuser",
                                    "password": "123",
                                    "playerName": "테스트"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 플레이어 이름이 비어 있는 경우
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "testuser",
                                    "password": "test-password-123",
                                    "playerName": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // 수정 - 김세훈
    @Test
    void rejectsBlankLoginCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username": "",
                                    "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // 수정 - 김세훈
    @Test
    void validatesJwtEvenOnPublicEndpoints() throws Exception {
        TestUser user = registerTestUser("jwt");

        // 1. 토큰 없이 공개 API 접근
        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk());

        // 2. 정상 JWT로 공개 API 접근
        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk());

        // 3. JWT 서명을 변조
        String[] parts = user.accessToken().split("\\.");
        String signature = parts[2];

        String tamperedSignature =
                (signature.charAt(0) == 'A' ? "B" : "A")
                        + signature.substring(1);

        String tamperedToken =
                parts[0] + "." + parts[1] + "." + tamperedSignature;

        // 4. 변조된 JWT로 공개 API 접근
        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());
    }

    // 수정 - 김세훈
    @Test
    void returnsConsistentErrorResponseForInvalidJwt() throws Exception {
        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message")
                        .value("인증 정보가 유효하지 않거나 인증이 필요합니다."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    // 수정 - 김세훈
    @Test
    void rejectsExpiredJwt() throws Exception {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("investment-game")
                .subject("1")
                .issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600))
                .claim("username", "expired-user")
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        mockMvc.perform(get("/api/leaderboard")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    private static int resultCount() throws SQLException {
        try (var connection = rootConnection(); var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT COUNT(*) FROM leaderboard")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private void finishGame(String id) throws Exception {
        for (int month = 1; month <= 11; month++) {
            mockMvc.perform(monthRequest(id, Integer.toString(month))).andExpect(status().isOk());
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

    private String createGameId() throws Exception {
        return createGameId(null);
    }

    private String createGameId(String accessToken) throws Exception {
        var request = post("/api/games");

        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }

        String body = mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(body).get("gameId").asText();
    }

    private String loadGame(String id) throws Exception {
        return mockMvc.perform(get("/api/games/" + id)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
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

    // 수정 - 김세훈
    private TestUser registerTestUser(String prefix) throws Exception {
        String username = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username,
                                "password", "test-password-123",
                                "playerName", prefix
                        ))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);

        return new TestUser(
                json.get("accessToken").asText(),
                json.get("userId").asInt()
        );
    }

    // 수정 - 김세훈
    private record TestUser(String accessToken, int userId) {}

    @TestConfiguration
    static class FixedSeedConfiguration {
        @Bean
        @Primary
        GameFactory fixedSeedGameFactory() {
            return new GameFactory(UUID::randomUUID, () -> Long.MIN_VALUE);
        }
    }
}
