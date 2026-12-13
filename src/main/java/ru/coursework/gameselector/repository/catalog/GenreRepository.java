package ru.coursework.gameselector.repository.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.entity.catalog.GenreEntity;

/** Предоставляет доступ к справочнику жанров для каталога и проверки пользовательских настроек. */
public interface GenreRepository extends JpaRepository<GenreEntity, Long> {

    Optional<GenreEntity> findByNameIgnoreCase(String name);
}
