package ru.coursework.gameselector.repository.selection;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.entity.selection.SelectionResultEntity;

/** Загружает результаты и историю подбора с ограничением по владельцу. */
public interface SelectionResultRepository extends JpaRepository<SelectionResultEntity, UUID> {

    Page<SelectionResultEntity> findAllByOwnerIdOrderByCalculatedAtDescIdAsc(UUID ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Optional<SelectionResultEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
