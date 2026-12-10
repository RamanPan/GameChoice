package ru.coursework.gameselector.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import liquibase.integration.spring.SpringLiquibase;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.entity.auth.UserEntity;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.entity.catalog.GenreEntity;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;
import ru.coursework.gameselector.entity.scenario.ScenarioCriterionEntity;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.entity.selection.ResultItemEntity;
import ru.coursework.gameselector.entity.selection.SelectionResultEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;
import ru.coursework.gameselector.enums.scenario.CriterionCode;
import ru.coursework.gameselector.enums.scenario.GoalType;
import ru.coursework.gameselector.enums.selection.SelectionStatus;
import ru.coursework.gameselector.repository.auth.RoleRepository;
import ru.coursework.gameselector.repository.auth.UserRepository;
import ru.coursework.gameselector.repository.catalog.GameRepository;
import ru.coursework.gameselector.repository.catalog.GenreRepository;
import ru.coursework.gameselector.repository.profile.UserProfileRepository;
import ru.coursework.gameselector.repository.scenario.SelectionScenarioRepository;
import ru.coursework.gameselector.repository.selection.SelectionResultRepository;

@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("postgres-test")
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceTest {

    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    private static final String TEST_HASH = "$2b$12$" + "a".repeat(53);
    private static final Instant CALCULATED_AT = Instant.parse("2026-11-12T10:00:00Z");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired private EntityManager entityManager;
    @Autowired private DataSource dataSource;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private UserProfileRepository profiles;
    @Autowired private GameRepository games;
    @Autowired private GenreRepository genres;
    @Autowired private SelectionScenarioRepository scenarios;
    @Autowired private SelectionResultRepository results;

    @Test
    void liquibaseCreatesAllTablesAndSecondLoadDoesNotDuplicateChangesOrRoles() throws Exception {
        List<String> tables =
                jdbc.queryForList("select tablename from pg_tables where schemaname = 'public'", String.class);
        assertThat(tables)
                .contains(
                        "users",
                        "roles",
                        "user_roles",
                        "user_profiles",
                        "games",
                        "genres",
                        "game_genres",
                        "game_languages",
                        "game_platforms",
                        "game_modes",
                        "profile_preferred_genres",
                        "selection_scenarios",
                        "scenario_criteria",
                        "selection_results",
                        "result_items");
        assertThat(jdbc.queryForObject("select count(*) from databasechangelog", Integer.class)).isEqualTo(7);
        SpringLiquibase secondLoad = new SpringLiquibase();
        secondLoad.setDataSource(dataSource);
        secondLoad.setChangeLog("classpath:db/changelog/db.changelog-master.yml");
        secondLoad.afterPropertiesSet();
        assertThat(jdbc.queryForObject("select count(*) from databasechangelog", Integer.class)).isEqualTo(7);
        assertThat(roles.findAll())
                .extracting(role -> role.getCode())
                .containsExactlyInAnyOrder(RoleCode.USER, RoleCode.ADMIN);
        assertThat(jdbc.queryForObject("select count(*) from games", Integer.class)).isZero();
    }

    @Test
    void repositoriesRoundTripRolesProfileAndAllCatalogCollectionsWithUnknownCritic() {
        UserEntity user = user("owner@example.test");
        user.addRole(roles.findById(RoleCode.USER).orElseThrow());
        GenreEntity genre = genres.save(new GenreEntity("RPG"));
        GameEntity game = game("Test RPG");
        game.addGenre(genre);
        game.addLanguage("ru");
        game.addPlatform("WINDOWS");
        game.addMode("SINGLE_PLAYER");
        games.save(game);
        UserProfileEntity profile = new UserProfileEntity(user, "Player");
        profile.addPreferredGenre(genre);
        profile.setPreferredLanguages(JsonNodeFactory.instance.arrayNode().add("ru"));
        profile.setPreferredPlatforms(JsonNodeFactory.instance.arrayNode().add("WINDOWS"));
        profile.setComputerCharacteristics(JsonNodeFactory.instance.objectNode().put("ramGb", 16));
        profiles.saveAndFlush(profile);
        Long gameId = game.getId();
        UUID userId = user.getId();
        entityManager.clear();

        UserEntity loaded = users.findByNormalizedEmail("owner@example.test").orElseThrow();
        assertThat(loaded.getRoles()).extracting(role -> role.getCode()).containsExactly(RoleCode.USER);
        UserProfileEntity loadedProfile = profiles.findWithGenresByUserId(userId).orElseThrow();
        assertThat(loadedProfile.getId()).isEqualTo(userId);
        assertThat(loadedProfile.getPreferredGenres()).extracting(GenreEntity::getName).containsExactly("RPG");
        assertThat(loadedProfile.getComputerCharacteristics().get("ramGb").intValue()).isEqualTo(16);
        GameEntity loadedGame = games.findDetailedById(gameId).orElseThrow();
        assertThat(loadedGame.getCriticRating()).isNull();
        assertThat(loadedGame.getCriticRatingSource()).isNull();
        assertThat(loadedGame.getGenres()).extracting(GenreEntity::getName).containsExactly("RPG");
        assertThat(loadedGame.getLanguages()).containsExactly("ru");
        assertThat(loadedGame.getPlatforms()).containsExactly("WINDOWS");
        assertThat(loadedGame.getModes()).containsExactly("SINGLE_PLAYER");
        assertThat(games.findByTitlePattern("test%", PageRequest.of(0, 10)).getContent())
                .extracting(GameEntity::getId)
                .containsExactly(gameId);
    }

    @Test
    void scenarioStoresEightCriteriaAndQueriesAreScopedToOwner() {
        UserEntity owner = user("owner@example.test");
        UserEntity other = user("other@example.test");
        SelectionScenarioEntity scenario = new SelectionScenarioEntity(owner, "Eight criteria");
        scenario.setFilters(
                JsonNodeFactory.instance
                        .objectNode()
                        .set("platforms", JsonNodeFactory.instance.arrayNode().add("WINDOWS").add("LINUX")));
        scenario.addCriterion(scalar(CriterionCode.PRICE_RUB, GoalType.UPPER, "3000"));
        scenario.addCriterion(scalar(CriterionCode.PLAYER_RATING, GoalType.LOWER, "80"));
        scenario.addCriterion(scalar(CriterionCode.CRITIC_RATING, GoalType.LOWER, "75"));
        scenario.addCriterion(
                new ScenarioCriterionEntity(
                        CriterionCode.MAIN_STORY_HOURS,
                        GoalType.RANGE,
                        null,
                        new BigDecimal("10"),
                        new BigDecimal("40"),
                        3));
        scenario.addCriterion(scalar(CriterionCode.GENRE_MATCH, GoalType.LOWER, "50"));
        scenario.addCriterion(scalar(CriterionCode.DIFFICULTY, GoalType.EXACT, "3"));
        scenario.addCriterion(scalar(CriterionCode.RELEASE_YEAR, GoalType.LOWER, "2020"));
        scenario.addCriterion(scalar(CriterionCode.DISK_GB, GoalType.UPPER, "100"));
        scenarios.saveAndFlush(scenario);
        UUID scenarioId = scenario.getId();
        entityManager.clear();

        SelectionScenarioEntity loaded = scenarios.findByIdAndOwnerId(scenarioId, owner.getId()).orElseThrow();
        assertThat(loaded.getCriteria()).hasSize(8);
        assertThat(loaded.getFilters().get("platforms")).hasSize(2);
        assertThat(scenarios.findByIdAndOwnerId(scenarioId, other.getId())).isEmpty();
        assertThat(scenarios.findAllByOwnerId(other.getId(), PageRequest.of(0, 10))).isEmpty();
        ScenarioCriterionEntity removed = loaded.getCriteria().iterator().next();
        loaded.removeCriterion(removed);
        scenarios.flush();
        assertThat(
                        jdbc.queryForObject(
                                "select count(*) from scenario_criteria where scenario_id = ?",
                                Integer.class,
                                scenarioId))
                .isEqualTo(7);
    }

    @Test
    void emailAndGenreNamesAreUniqueAfterNormalizationAndForeignKeysRejectOrphans() throws Exception {
        UserEntity user = user(" Owner@Example.test ");
        GenreEntity genre = genres.saveAndFlush(new GenreEntity("RPG"));
        assertThat(user.getNormalizedEmail()).isEqualTo("owner@example.test");
        assertRejected(
                "23505",
                "insert into users(id, normalized_email, password_hash) values (?, ?, ?)",
                UUID.randomUUID(),
                "owner@example.test",
                TEST_HASH);
        assertRejected(
                "23514",
                "insert into users(id, normalized_email, password_hash) values (?, ?, ?)",
                UUID.randomUUID(),
                "UPPER@example.test",
                TEST_HASH);
        assertRejected("23514", "update users set password_hash = 'plaintext' where id = ?", user.getId());
        assertRejected("23505", "insert into genres(name) values ('rpg')");
        assertRejected("23503", "insert into game_genres(game_id, genre_id) values (?, ?)", -1L, genre.getId());
        assertRejected(
                "23503",
                "insert into selection_scenarios(id, owner_id, name) values (?, ?, ?)",
                UUID.randomUUID(),
                UUID.randomUUID(),
                "orphan");
    }

    @ParameterizedTest
    @CsvSource({
        "price_rub,-1",
        "price_rub,NaN",
        "player_rating,-1",
        "player_rating,101",
        "critic_rating,101",
        "difficulty,0",
        "difficulty,6",
        "disk_gb,0",
        "disk_gb,-1",
        "disk_gb,NaN",
        "main_story_hours,-1",
        "release_year,0"
    })
    void catalogCheckConstraintsRejectInvalidValues(String column, String value) throws Exception {
        GameEntity game = games.saveAndFlush(game("Constraint game"));
        assertRejected("23514", "update games set " + column + " = '" + value + "' where id = ?", game.getId());
    }

    @Test
    void knownCriticRequiresSourceAndDateAndCollectionValuesAreUnique() throws Exception {
        GameEntity game = games.saveAndFlush(game("Metadata"));
        assertRejected("23514", "update games set critic_rating = 80 where id = ?", game.getId());
        game.setCriticRating(80, "Test source", CALCULATED_AT);
        game.addLanguage("ru");
        games.flush();
        assertRejected("23505", "insert into game_languages(game_id, language_code) values (?, 'ru')", game.getId());
        assertRejected("23514", "insert into game_modes(game_id, mode_code) values (?, 'INVALID')", game.getId());
        assertThat(games.findById(game.getId()).orElseThrow().getCriticRating()).isEqualTo(80);
    }

    @Test
    void criteriaRejectDuplicateCodeWrongTypeRangeWeightsAndNonFiniteTargets() throws Exception {
        SelectionScenarioEntity scenario = scenario(user("owner@example.test"));
        scenario.addCriterion(scalar(CriterionCode.PRICE_RUB, GoalType.UPPER, "2000"));
        scenarios.flush();
        String insert =
                "insert into scenario_criteria(scenario_id, criterion_code, goal_type, target_value, weight) "
                        + "values (?, ?, ?, ?::numeric, ?)";
        assertRejected("23505", insert, scenario.getId(), "PRICE_RUB", "UPPER_BOUND", "100", 2);
        assertRejected("23514", insert, scenario.getId(), "DISK_GB", "LOWER_BOUND", "100", 2);
        assertRejected("23514", insert, scenario.getId(), "DISK_GB", "UPPER_BOUND", "0", 2);
        assertRejected("23514", insert, scenario.getId(), "DISK_GB", "UPPER_BOUND", "Infinity", 2);
        assertRejected("23514", insert, scenario.getId(), "DISK_GB", "UPPER_BOUND", "NaN", 2);
        assertRejected("23514", insert, scenario.getId(), "DIFFICULTY", "EXACT", "2.5", 2);
        assertRejected("23514", insert, scenario.getId(), "PLAYER_RATING", "LOWER_BOUND", "80", 0);
        assertRejected("23514", insert, scenario.getId(), "PLAYER_RATING", "LOWER_BOUND", "80", 6);
        assertRejected(
                "23514",
                "insert into scenario_criteria(scenario_id, criterion_code, goal_type, min_value, max_value, weight) "
                        + "values (?, 'MAIN_STORY_HOURS', 'RANGE', 20, 10, 2)",
                scenario.getId());
    }

    @Test
    void resultSnapshotsAndRankingSurviveEditingAndDeletionOfGameAndScenario() {
        UserEntity owner = user("owner@example.test");
        UserEntity other = user("other@example.test");
        SelectionScenarioEntity scenario = scenario(owner);
        GameEntity game = games.saveAndFlush(game("Original title"));
        Long gameId = game.getId();
        UUID scenarioId = scenario.getId();
        SelectionResultEntity result = completedResult(owner, scenario, game);
        results.saveAndFlush(result);
        UUID resultId = result.getId();
        game.setTitle("Edited title");
        game.setPriceRub(new BigDecimal("999"));
        games.flush();
        entityManager.clear();
        SelectionResultEntity beforeDeletion = results.findByIdAndOwnerId(resultId, owner.getId()).orElseThrow();
        assertThat(beforeDeletion.getItems()).hasSize(1);
        assertThat(beforeDeletion.getItems().getFirst().getGameSnapshot().get("title").asText())
                .isEqualTo("Original title");
        assertThat(results.findByIdAndOwnerId(resultId, other.getId())).isEmpty();
        assertThat(results.findAllByOwnerIdOrderByCalculatedAtDescIdAsc(other.getId(), PageRequest.of(0, 10)))
                .isEmpty();
        games.deleteById(gameId);
        scenarios.deleteById(scenarioId);
        entityManager.flush();
        entityManager.clear();

        SelectionResultEntity history = results.findByIdAndOwnerId(resultId, owner.getId()).orElseThrow();
        assertThat(history.getScenario()).isNull();
        assertThat(history.getSelectedGame()).isNull();
        assertThat(history.getOriginalScenarioId()).isEqualTo(scenarioId);
        assertThat(history.getSelectedGameOriginalId()).isEqualTo(gameId);
        ResultItemEntity item = history.getItems().getFirst();
        assertThat(item.getGame()).isNull();
        assertThat(item.getOriginalGameId()).isEqualTo(gameId);
        assertThat(item.getRank()).isEqualTo(1);
        assertThat(item.getMaxDeviation()).isEqualByComparingTo("0.123456789012345678901234");
        assertThat(item.getGameSnapshot().get("title").asText()).isEqualTo("Original title");
        assertThat(item.getActualValues().get("PRICE_RUB").decimalValue()).isEqualByComparingTo("100");
        assertThat(history.getSnapshot().get("candidates").get(0).get("title").asText()).isEqualTo("Original title");
        ((ObjectNode) history.getSnapshot()).put("algorithmVersion", "tampered");
        assertThat(history.getSnapshot().get("algorithmVersion").asText()).isEqualTo("contract-v1");
        assertThatThrownBy(() -> history.getItems().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void historyRejectsSqlMutationWrongOwnerAndDuplicateRanks() throws Exception {
        UserEntity owner = user("owner@example.test");
        UserEntity other = user("other@example.test");
        SelectionScenarioEntity scenario = scenario(owner);
        GameEntity game = games.saveAndFlush(game("Original title"));
        SelectionResultEntity result = results.saveAndFlush(completedResult(owner, scenario, game));
        assertRejected("23514", "update selection_results set snapshot = '{}'::jsonb where id = ?", result.getId());
        assertRejected("23514", "update result_items set max_deviation = 0 where result_id = ?", result.getId());
        assertRejected("23503", "delete from users where id = ?", owner.getId());
        assertRejected("23514", "delete from selection_results where id = ?", result.getId());
        assertRejected("23514", "delete from result_items where result_id = ?", result.getId());
        assertRejected(
                "23503",
                "insert into selection_results(id, owner_id, scenario_id, original_scenario_id, "
                        + "calculated_at, status, snapshot, excluded_count, exclusion_reasons) "
                        + "values (?, ?, ?, ?, now(), 'NO_ALTERNATIVES', ?::jsonb, 0, '[]'::jsonb)",
                UUID.randomUUID(),
                other.getId(),
                scenario.getId(),
                scenario.getId(),
                snapshot(scenario, game).toString());
        assertRejected(
                "23505",
                "insert into result_items(result_id, rank, original_game_id, max_deviation, sum_deviation, "
                        + "game_snapshot, actual_values, deviations) values (?, 1, 999999, 0, 0, '{}', '{}', '{}')",
                result.getId());
        assertRejected(
                "23514",
                "insert into selection_results(id, owner_id, original_scenario_id, calculated_at, "
                        + "status, snapshot, excluded_count, exclusion_reasons) values (?, ?, ?, now(), 'SUCCESS', ?::jsonb, 0, '[]')",
                UUID.randomUUID(),
                owner.getId(),
                scenario.getId(),
                snapshot(scenario, game).toString());
    }

    @Test
    void emptyResultHistoryAlsoRejectsDeletion() throws Exception {
        UserEntity owner = user("owner@example.test");
        SelectionScenarioEntity scenario = scenario(owner);
        GameEntity game = games.saveAndFlush(game("Excluded candidate"));
        SelectionResultEntity noAlternatives =
                results.saveAndFlush(
                        new SelectionResultEntity(
                                owner,
                                scenario,
                                CALCULATED_AT,
                                SelectionStatus.NO_ALTERNATIVES,
                                null,
                                snapshot(scenario, game),
                                JsonNodeFactory.instance.arrayNode(),
                                null));
        assertRejected("23514", "delete from selection_results where id = ?", noAlternatives.getId());
    }

    @Test
    void equalityIsStableAcrossPersistAndDetachedHibernateProxy() {
        GameEntity game = game("Equality");
        assertThat(game).isNotEqualTo(game("Another transient game"));
        Set<GameEntity> set = new HashSet<>();
        set.add(game);
        games.saveAndFlush(game);
        assertThat(set).contains(game);
        Long id = game.getId();
        entityManager.clear();
        GameEntity proxy = entityManager.getReference(GameEntity.class, id);
        assertThat(Hibernate.isInitialized(proxy)).isFalse();
        assertThat(proxy.equals(game)).isTrue();
        assertThat(game.equals(proxy)).isTrue();
        assertThat(proxy.hashCode()).isEqualTo(game.hashCode());
        assertThat(Hibernate.isInitialized(proxy)).isFalse();
    }

    @Test
    void mutableAggregatesRejectLostUpdates() {
        GameEntity game = games.saveAndFlush(game("Versioned"));
        jdbc.update("update games set version = version + 1 where id = ?", game.getId());
        game.setTitle("Stale update");
        assertThatThrownBy(entityManager::flush).isInstanceOf(OptimisticLockException.class);
    }

    private UserEntity user(String email) {
        return users.saveAndFlush(new UserEntity(email, TEST_HASH));
    }

    private GameEntity game(String title) {
        return new GameEntity(title, 2024, new BigDecimal("100"), new BigDecimal("20"));
    }

    private SelectionScenarioEntity scenario(UserEntity owner) {
        return scenarios.saveAndFlush(new SelectionScenarioEntity(owner, "Test scenario"));
    }

    private ScenarioCriterionEntity scalar(CriterionCode code, GoalType type, String target) {
        return new ScenarioCriterionEntity(code, type, new BigDecimal(target), null, null, 3);
    }

    private ObjectNode snapshot(SelectionScenarioEntity scenario, GameEntity game) {
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();
        snapshot.put("schemaVersion", 1);
        snapshot.put("algorithmVersion", "contract-v1");
        snapshot.put("scenarioId", scenario.getId().toString());
        snapshot.putArray("criterionGoals")
                .addObject()
                .put("code", "PRICE_RUB")
                .put("target", 1000)
                .put("weight", 3)
                .put("scale", 1000);
        snapshot.putObject("filters");
        snapshot.putArray("preferredGenres").add("RPG");
        snapshot.putArray("candidates")
                .addObject()
                .put("gameId", game.getId())
                .put("title", game.getTitle())
                .putObject("values")
                .put("PRICE_RUB", game.getPriceRub());
        return snapshot;
    }

    private SelectionResultEntity completedResult(UserEntity owner, SelectionScenarioEntity scenario, GameEntity game) {
        JsonNode gameSnapshot = JsonNodeFactory.instance.objectNode().put("title", game.getTitle());
        JsonNode actual = JsonNodeFactory.instance.objectNode().put("PRICE_RUB", game.getPriceRub());
        JsonNode deviations = JsonNodeFactory.instance.objectNode().put("PRICE_RUB", 0);
        SelectionResultEntity result =
                new SelectionResultEntity(
                        owner,
                        scenario,
                        CALCULATED_AT,
                        SelectionStatus.SUCCESS,
                        game,
                        snapshot(scenario, game),
                        JsonNodeFactory.instance.arrayNode(),
                        null);
        result.addItem(
                new ResultItemEntity(
                        1,
                        game,
                        new BigDecimal("0.123456789012345678901234"),
                        new BigDecimal("0.5"),
                        gameSnapshot,
                        actual,
                        deviations));
        return result;
    }

    private void assertRejected(String sqlState, String sql, Object... args) throws SQLException {
        // A failed statement aborts a PostgreSQL transaction. Roll back to a savepoint
        // so each assertion tests its own constraint, rather than the previous failure.
        Connection connection = DataSourceUtils.getConnection(dataSource);
        Savepoint savepoint = connection.setSavepoint();
        try {
            DataIntegrityViolationException error =
                    catchThrowableOfType(() -> jdbc.update(sql, args), DataIntegrityViolationException.class);
            assertThat(error).as("Expected PostgreSQL SQLSTATE %s", sqlState).isNotNull();
            assertThat(error.getMostSpecificCause()).isInstanceOf(SQLException.class);
            assertThat(((SQLException) error.getMostSpecificCause()).getSQLState()).isEqualTo(sqlState);
        } finally {
            connection.rollback(savepoint);
            connection.releaseSavepoint(savepoint);
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }
}
