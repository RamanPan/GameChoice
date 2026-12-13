package ru.coursework.gameselector.repository.scenario;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.coursework.gameselector.entity.scenario.SelectionScenarioEntity;
import ru.coursework.gameselector.repository.projection.scenario.ScenarioActiveCount;

/** Выполняет выборку сценариев владельца и подсчёт их активных критериев. */
public interface SelectionScenarioRepository extends JpaRepository<SelectionScenarioEntity, UUID> {
    @Query(
            "select s.id as scenarioId, count(c) as activeCount "
                    + "from SelectionScenarioEntity s left join s.criteria c on c.enabled=true "
                    + "where s.owner.id=:ownerId and s.id in :ids group by s.id")
    java.util.List<ScenarioActiveCount> activeCounts(
            @Param("ownerId") UUID ownerId, @Param("ids") java.util.List<UUID> ids);

    @Query(
            "select s from SelectionScenarioEntity s where s.owner.id = :ownerId "
                    + "order by s.audit.createdAt desc, s.id asc")
    Page<SelectionScenarioEntity> findAllByOwnerId(@Param("ownerId") UUID ownerId, Pageable pageable);

    // One statement observes a consistent aggregate revision, including the frozen genre labels.
    @EntityGraph(attributePaths = {"criteria", "preferredGenres"})
    Optional<SelectionScenarioEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
