package ru.coursework.gameselector.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.coursework.gameselector.security.TestJwtKey;

@SpringBootTest(properties = "spring.liquibase.change-log=classpath:db/changelog/db.changelog-demo.yml")
@ActiveProfiles("postgres-test")
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class CatalogTaxonomyMigrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17.11-bookworm");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", TestJwtKey::encoded);
    }

    @Autowired JdbcTemplate jdbc;

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private void apply(String file) throws Exception {
        jdbc.execute(new ClassPathResource("db/changelog/changes/" + file).getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    void freshDatabaseHasExpandedGenresAndConsoleVersions() {
        assertThat(count("genres")).isEqualTo(40);
        assertThat(count("games")).isEqualTo(27);
        var genres =
                jdbc.queryForList(
                        "select g.name from genres g join game_genres gg on gg.genre_id=g.id where gg.game_id=900018",
                        String.class);
        assertThat(genres).contains("Shooter", "FPS", "Action RPG", "Open World", "Stealth");
        var platforms =
                jdbc.queryForList("select platform_code from game_platforms where game_id=900018", String.class);
        assertThat(platforms).contains("WINDOWS", "PS4", "PS5", "XBOX_ONE", "XBOX_SERIES", "NINTENDO_SWITCH_2");
        assertThat(jdbc.queryForObject("select count(*) from genres where name='JRPG'", Integer.class)).isEqualTo(1);
    }

    @Test
    void supplementalDataCanBeAppliedAgainWithoutDuplicates() throws Exception {
        var before = List.of(count("genres"), count("game_genres"), count("game_platforms"));
        apply("009-expanded-genres.sql");
        apply("010-demo-taxonomy.sql");
        assertThat(List.of(count("genres"), count("game_genres"), count("game_platforms"))).isEqualTo(before);
    }

    @Test
    void enrichmentDoesNotTouchGamesOutsideDemoOrDuplicateRussianGenres() throws Exception {
        jdbc.update("update games set is_demo=false where id=900018");
        jdbc.update("delete from game_genres where game_id=900018");
        jdbc.update("delete from game_platforms where game_id=900018");
        jdbc.update("update genres set name='JRPG — японские ролевые игры' where name='JRPG'");
        long before = count("genres");
        apply("009-expanded-genres.sql");
        apply("010-demo-taxonomy.sql");
        assertThat(count("genres")).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from game_genres where game_id=900018", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("select count(*) from game_platforms where game_id=900018", Integer.class))
                .isZero();
    }
}
