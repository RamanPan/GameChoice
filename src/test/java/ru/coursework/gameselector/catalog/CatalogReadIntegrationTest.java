package ru.coursework.gameselector.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.security.TestJwtKey;

@SpringBootTest(
        properties = {
            "spring.jpa.properties.hibernate.generate_statistics=true",
            "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"
        })
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
@Transactional
@Testcontainers(disabledWithoutDocker = true)
class CatalogReadIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired GameRepository games;
    @Autowired GenreRepository genres;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired JwtEncoder encoder;
    @Autowired EntityManager entityManager;
    private GenreEntity rpg;
    private GenreEntity strategy;
    private GenreEntity action;
    private GameEntity alpha;
    private GameEntity beta;
    private GameEntity gamma;
    private GameEntity literal;
    private String bearer;

    @BeforeEach
    void fixtures() {
        var user = users.save(new UserEntity("catalog-read@example.test", "$2b$12$" + "a".repeat(53)));
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        users.flush();
        Instant now = Instant.now();
        bearer =
                "Bearer "
                        + encoder.encode(
                                        JwtEncoderParameters.from(
                                                JwsHeader.with(MacAlgorithm.HS256).build(),
                                                JwtClaimsSet.builder()
                                                        .issuer("game-selector")
                                                        .audience(List.of("game-selector"))
                                                        .subject(user.getId().toString())
                                                        .issuedAt(now)
                                                        .expiresAt(now.plusSeconds(900))
                                                        .claim("roles", List.of("USER"))
                                                        .build()))
                                .getTokenValue();
        rpg = genres.save(new GenreEntity("RPG"));
        strategy = genres.save(new GenreEntity("Strategy"));
        action = genres.saveAndFlush(new GenreEntity("Action"));
        alpha = game("Alpha WAR", "Tactical campaign", 2020, "100", 90, null);
        alpha.addGenre(rpg);
        alpha.addGenre(strategy);
        alpha.addPlatform("WINDOWS");
        alpha.addPlatform("LINUX");
        alpha.addLanguage("en");
        alpha.addLanguage("ru");
        alpha.addMode("SINGLE_PLAYER");
        beta = game("beta war", "Different tactics", 2022, "200", 80, 80);
        beta.addGenre(strategy);
        beta.addGenre(action);
        beta.addPlatform("WINDOWS");
        beta.addLanguage("de");
        beta.addMode("COOPERATIVE");
        gamma = game("Gamma", "A story about WAR", 2018, "50", null, 70);
        gamma.addGenre(action);
        gamma.addPlatform("MACOS");
        gamma.addLanguage("ru");
        gamma.addMode("MULTIPLAYER");
        literal = game("100%_literal\\path", null, 2024, "0", 95, 95);
        games.saveAllAndFlush(List.of(alpha, beta, gamma, literal));
        entityManager.clear();
    }

    @Test
    void caseInsensitiveSearchCoversTitleDescriptionAndEmptyQ() throws Exception {
        assertThat(ids(search(get("/api/v1/games").param("q", "wAr"))))
                .containsExactly(alpha.getId(), beta.getId(), gamma.getId());
        assertThat(ids(search(get("/api/v1/games").param("q", "ALPHA")))).containsExactly(alpha.getId());
        for (String q : List.of("", "   ")) {
            assertThat(search(get("/api/v1/games").param("q", q)).get("totalElements").intValue()).isEqualTo(4);
        }
        for (String q : List.of("%", "_", "\\path", "%_literal\\path")) {
            assertThat(ids(search(get("/api/v1/games").param("q", q)))).containsExactly(literal.getId());
        }
    }

    @Test
    void multipleGenreJoinsHaveOrSemanticsAndExactCountWithoutDuplicates() throws Exception {
        JsonNode page =
                search(get("/api/v1/games").param("genreIds", rpg.getId() + "," + strategy.getId()).param("size", "1"));
        assertThat(page.get("totalElements").intValue()).isEqualTo(2);
        assertThat(page.get("totalPages").intValue()).isEqualTo(2);
        assertThat(ids(page)).containsExactly(alpha.getId());
        JsonNode second =
                search(
                        get("/api/v1/games")
                                .param("genreIds", rpg.getId().toString(), strategy.getId().toString())
                                .param("size", "1")
                                .param("page", "1"));
        assertThat(ids(second)).containsExactly(beta.getId());
        assertThat(second.get("totalElements").intValue()).isEqualTo(2);
        assertThat(ids(search(get("/api/v1/games").param("genreIds", rpg.getId().toString(), rpg.getId().toString()))))
                .containsExactly(alpha.getId());
    }

    @Test
    void orWithinCategoriesAndAndBetweenCategoriesWithInclusiveRanges() throws Exception {
        assertThat(ids(search(get("/api/v1/games").param("platforms", "WINDOWS,LINUX"))))
                .containsExactly(alpha.getId(), beta.getId());
        assertThat(ids(search(get("/api/v1/games").param("languages", "ru", "de"))))
                .containsExactly(alpha.getId(), beta.getId(), gamma.getId());
        JsonNode page =
                search(
                        get("/api/v1/games")
                                .param("q", "war")
                                .param("genreIds", rpg.getId().toString(), strategy.getId().toString())
                                .param("platforms", "WINDOWS,LINUX")
                                .param("languages", "ru")
                                .param("yearFrom", "2020")
                                .param("yearTo", "2022")
                                .param("priceFrom", "100")
                                .param("priceTo", "150"));
        assertThat(ids(page)).containsExactly(alpha.getId());
        assertThat(ids(search(get("/api/v1/games").param("priceFrom", "100.00").param("priceTo", "100.00"))))
                .containsExactly(alpha.getId());
        assertThat(ids(search(get("/api/v1/games").param("yearFrom", "2020").param("yearTo", "2022"))))
                .containsExactly(alpha.getId(), beta.getId());
        assertThat(ids(search(get("/api/v1/games").param("priceTo", "50"))))
                .containsExactly(gamma.getId(), literal.getId());
        assertThat(ids(search(get("/api/v1/games").param("yearFrom", "2024")))).containsExactly(literal.getId());
    }

    @Test
    void emptyAndOutOfRangePagesHaveStableMetadata() throws Exception {
        for (MockHttpServletRequestBuilder request :
                List.of(
                        get("/api/v1/games").param("q", "no-such-title"),
                        get("/api/v1/games").param("genreIds", "999999"),
                        get("/api/v1/games")
                                .param("genreIds", action.getId().toString())
                                .param("platforms", "WINDOWS")
                                .param("languages", "ru"))) {
            JsonNode result = search(request);
            assertThat(result.get("content")).isEmpty();
            assertThat(result.get("totalElements").intValue()).isZero();
            assertThat(result.get("totalPages").intValue()).isZero();
            assertThat(result.get("first").asBoolean()).isTrue();
            assertThat(result.get("last").asBoolean()).isTrue();
        }
        JsonNode outside = search(get("/api/v1/games").param("page", "99").param("size", "2"));
        assertThat(outside.get("content")).isEmpty();
        assertThat(outside.get("totalElements").intValue()).isEqualTo(4);
        assertThat(outside.get("totalPages").intValue()).isEqualTo(2);
    }

    @Test
    void allowlistedOrderingUsesIdTieBreakCaseInsensitiveTitleAndNullsLast() throws Exception {
        var tie = games.saveAndFlush(game("Tie", null, 2020, "100", 90, 70));
        entityManager.clear();
        JsonNode prices = search(get("/api/v1/games").param("sort", "priceRub,asc"));
        assertThat(ids(prices))
                .containsExactly(literal.getId(), gamma.getId(), alpha.getId(), tie.getId(), beta.getId());
        assertThat(prices.get("sort").toString()).isEqualTo("[\"priceRub,asc\",\"id,asc\"]");
        assertThat(ids(search(get("/api/v1/games").param("sort", "title,asc"))))
                .containsExactly(literal.getId(), alpha.getId(), beta.getId(), gamma.getId(), tie.getId());
        JsonNode critics = search(get("/api/v1/games").param("sort", "criticRating,desc"));
        assertThat(ids(critics))
                .containsExactly(literal.getId(), beta.getId(), gamma.getId(), tie.getId(), alpha.getId());
        assertThat(critics.get("content").get(4).get("criticRating").isNull()).isTrue();
        JsonNode repeated = search(get("/api/v1/games").param("sort", "priceRub,desc", "title,asc").param("size", "2"));
        assertThat(ids(repeated)).containsExactly(beta.getId(), alpha.getId());
        assertThat(ids(search(get("/api/v1/games").param("sort", "id,desc").param("size", "2"))))
                .containsExactly(tie.getId(), literal.getId());
    }

    @ParameterizedTest
    @CsvSource(
            value = {
                "size|0",
                "size|51",
                "size|1.5",
                "page|-1",
                "page|x",
                "page|2147483647",
                "sort|passwordHash,asc",
                "sort|genres.name,asc",
                "sort|title,sideways",
                "sort|id,asc,title,asc",
                "sort|",
                "genreIds|0",
                "genreIds|-1",
                "genreIds|1.5",
                "genreIds|abc",
                "genreIds|1,,2",
                "platforms|UNKNOWN",
                "languages|unknown",
                "yearFrom|0",
                "yearTo|10000",
                "yearFrom|2020.5",
                "priceFrom|-1",
                "priceTo|NaN",
                "priceFrom|Infinity",
                "priceFrom|1e999999",
                "priceTo|0.001"
            },
            delimiter = '|',
            nullValues = "<null>")
    void invalidQueryValuesReturnSafe400(String field, String value) throws Exception {
        mvc.perform(get("/api/v1/games").header("Authorization", bearer).param(field, value == null ? "" : value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors." + field).exists())
                .andExpect(jsonPath("$.path").value("/api/v1/games"));
    }

    @Test
    void reversedRangesRepeatedScalarsUnknownKeysAndLongQAreRejected() throws Exception {
        for (MockHttpServletRequestBuilder request :
                List.of(
                        get("/api/v1/games").param("yearFrom", "2022").param("yearTo", "2020"),
                        get("/api/v1/games").param("priceFrom", "100").param("priceTo", "50"),
                        get("/api/v1/games").param("page", "0", "1"),
                        get("/api/v1/games").param("q", "a", "b"),
                        get("/api/v1/games").param("sort", "id,asc", "id,desc"),
                        get("/api/v1/games").param("unsupported", "x"),
                        get("/api/v1/games").param("q", "x".repeat(201)))) {
            mvc.perform(request.header("Authorization", bearer)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void cardsAndDetailExposeDemoProvenanceNullableRatingsAndCurrentReferences() throws Exception {
        JsonNode cards = search(get("/api/v1/games"));
        JsonNode first = cards.get("content").get(0);
        assertThat(first.get("criticRating").isNull()).isTrue();
        assertThat(first.get("is_demo").asBoolean()).isTrue();
        assertThat(first.get("dataSource").asText()).isEqualTo("TEST_FIXTURE");
        assertThat(first.get("dataUpdatedAt").asText()).isEqualTo("2026-01-01T00:00:00Z");
        assertThat(first.get("platforms")).hasSize(2);
        assertThat(first.has("passwordHash")).isFalse();
        entityManager.createNativeQuery("update genres set name = 'Role Playing' where id = :id")
                .setParameter("id", rpg.getId())
                .executeUpdate();
        entityManager.clear();
        mvc.perform(get("/api/v1/games/" + alpha.getId()).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genres[0].name").value("Role Playing"))
                .andExpect(jsonPath("$.mainStoryHours").value(20.5))
                .andExpect(jsonPath("$.difficulty").value(3))
                .andExpect(jsonPath("$.diskGb").value(12.345))
                .andExpect(jsonPath("$.languages.length()").value(2))
                .andExpect(jsonPath("$.modes[0]").value("SINGLE_PLAYER"))
                .andExpect(jsonPath("$.ageRating").value("12+"))
                .andExpect(jsonPath("$.sourceUrl").value("https://example.test/game"))
                .andExpect(jsonPath("$.criticRating").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.is_demo").value(true));
        mvc.perform(get("/api/v1/games/999999").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("GAME_NOT_FOUND"));
        games.deleteById(literal.getId());
        games.flush();
        entityManager.clear();
        assertThat(ids(search(get("/api/v1/games")))).doesNotContain(literal.getId());
    }

    @Test
    void documentedBearerAccessAndReadOnlyRoutesAndReferenceEndpointsArePreserved() throws Exception {
        mvc.perform(get("/api/v1/games")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/games/" + alpha.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/games").cookie(new Cookie("game_selector_token", bearer.substring(7))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/games").header("Authorization", bearer)).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/v1/games/" + alpha.getId()).header("Authorization", bearer))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/v1/admin/games/" + alpha.getId()).header("Authorization", bearer))
                .andExpect(status().isForbidden());
        for (String reference : List.of("genres", "platforms", "languages", "modes", "age-ratings")) {
            mvc.perform(get("/api/v1/reference/" + reference).header("Authorization", bearer))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/v1/games/bad").header("Authorization", bearer)).andExpect(status().isBadRequest());
        assertThat(games.count()).isEqualTo(4);
    }

    @Test
    void sqlCountIsBoundedForOneTenAndFiftyCardsAndDetail() throws Exception {
        GenreEntity genre = genres.getReferenceById(rpg.getId());
        for (int i = 0; i < 56; i++) {
            var game = game("Batch " + i, "SQL fixture", 2024, "10", 80, null);
            game.addGenre(genre);
            game.addPlatform("WINDOWS");
            game.addPlatform("LINUX");
            game.addLanguage("en");
            game.addMode("SINGLE_PLAYER");
            games.save(game);
        }
        games.flush();
        var stats = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        Long baseline = null;
        for (int size : List.of(1, 10, 50)) {
            entityManager.clear();
            stats.clear();
            JsonNode response = search(get("/api/v1/games").param("size", Integer.toString(size)));
            assertThat(response.get("content")).hasSize(size);
            long statements = stats.getPrepareStatementCount();
            System.out.printf("Catalog SQL: page size=%d, SELECTs=%d%n", size, statements);
            assertThat(statements).isLessThanOrEqualTo(4);
            if (baseline != null) {
                assertThat(statements).isEqualTo(baseline);
            }
            baseline = statements;
        }
        entityManager.clear();
        stats.clear();
        mvc.perform(get("/api/v1/games/" + alpha.getId()).header("Authorization", bearer)).andExpect(status().isOk());
        System.out.printf("Catalog SQL: detail SELECTs=%d%n", stats.getPrepareStatementCount());
        assertThat(stats.getPrepareStatementCount()).isLessThanOrEqualTo(4);
    }

    private GameEntity game(String title, String description, int year, String price, Integer player, Integer critic) {
        var game = new GameEntity(title, year, new BigDecimal(price), new BigDecimal("12.345"));
        game.setDescription(description);
        game.setPlayerRating(player);
        if (critic != null) {
            game.setCriticRating(critic, "Fixture critic source", Instant.parse("2026-01-01T00:00:00Z"));
        }
        game.setMainStoryHours(new BigDecimal("20.5"));
        game.setDifficulty(3);
        game.setAgeRating("12+");
        game.setMinSystemRequirements("8 GB RAM");
        game.setSourceUrl("https://example.test/game");
        game.setCoverUrl("https://example.test/cover.png");
        game.setDataSource("TEST_FIXTURE");
        game.setDataUpdatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        game.setDemo(true);
        return game;
    }

    private JsonNode search(MockHttpServletRequestBuilder request) throws Exception {
        return mapper.readTree(
                mvc.perform(request.header("Authorization", bearer))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());
    }

    private List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("content").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }
}
