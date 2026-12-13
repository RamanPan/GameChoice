package ru.coursework.gameselector.repository.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.entity.catalog.GenreEntity;

public interface GenreRepository extends JpaRepository<GenreEntity, Long> {

    Optional<GenreEntity> findByNameIgnoreCase(String name);
}
