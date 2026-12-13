package ru.coursework.gameselector.repository.auth;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.entity.auth.UserEntity;

/** Находит учётные записи по нормализованному адресу электронной почты. */
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByNormalizedEmail(String normalizedEmail);
}
