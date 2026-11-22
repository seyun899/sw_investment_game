package com.sw.investmentgame.game.api;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sw.investmentgame.game.domain.GameFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetDatabase() throws SQLException {
        try (Connection connection = rootConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM games");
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
