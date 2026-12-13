package ru.coursework.gameselector.repository.profile;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.coursework.gameselector.entity.profile.UserProfileEntity;

/** Загружает профиль по идентификатору пользователя вместе с предпочтительными жанрами. */
public interface UserProfileRepository extends JpaRepository<UserProfileEntity, UUID> {

    @EntityGraph(attributePaths = "preferredGenres")
    @Query("select p from UserProfileEntity p where p.id = :userId")
    Optional<UserProfileEntity> findWithGenresByUserId(@Param("userId") UUID userId);
}
