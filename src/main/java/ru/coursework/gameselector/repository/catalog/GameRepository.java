package ru.coursework.gameselector.repository.catalog;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.repository.projection.catalog.GameGenreRow;
import ru.coursework.gameselector.repository.projection.catalog.GamePlatformRow;

/** Загружает игры для поиска, просмотра карточек и формирования набора кандидатов. */
public interface GameRepository extends JpaRepository<GameEntity, Long>, JpaSpecificationExecutor<GameEntity> {
    @Query("select distinct g from GameEntity g left join fetch g.genres order by g.id")
    List<GameEntity> findSelectionCatalog();

    @Query("select distinct g from GameEntity g left join fetch g.platforms")
    List<GameEntity> initializeSelectionPlatforms();

    @Query("select distinct g from GameEntity g left join fetch g.languages")
    List<GameEntity> initializeSelectionLanguages();

    @Query("select distinct g from GameEntity g left join fetch g.modes")
    List<GameEntity> initializeSelectionModes();

    @EntityGraph(attributePaths = "genres")
    @Query("select g from GameEntity g where g.id = :id")
    Optional<GameEntity> findDetailedById(@Param("id") Long id);

    @Query("select g from GameEntity g where lower(g.title) like lower(:pattern) escape '\\'")
    Page<GameEntity> findByTitlePattern(@Param("pattern") String escapedLikePattern, Pageable pageable);

    @Query("select distinct language from GameEntity g join g.languages language where language in :values")
    Set<String> findExistingLanguageCodes(@Param("values") Set<String> values);

    @Query("select distinct platform from GameEntity g join g.platforms platform where platform in :values")
    Set<String> findExistingPlatformCodes(@Param("values") Set<String> values);

    @Query(
            "select g.id as gameId, genre.id as genreId, genre.name as name, genre.version as version "
                    + "from GameEntity g join g.genres genre where g.id in :ids")
    List<GameGenreRow> findGenreRowsByGameIds(@Param("ids") List<Long> ids);

    @Query(
            "select g.id as gameId, platform as code "
                    + "from GameEntity g join g.platforms platform where g.id in :ids")
    List<GamePlatformRow> findPlatformRowsByGameIds(@Param("ids") List<Long> ids);
}
