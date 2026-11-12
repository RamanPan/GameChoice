package ru.coursework.gameselector.selection.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SelectionResultRepository extends JpaRepository<SelectionResultEntity, UUID> {

    Page<SelectionResultEntity> findAllByOwnerIdOrderByCalculatedAtDescIdAsc(UUID ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Optional<SelectionResultEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
