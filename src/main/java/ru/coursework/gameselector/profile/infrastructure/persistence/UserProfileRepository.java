package ru.coursework.gameselector.profile.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfileEntity, UUID> {

    @EntityGraph(attributePaths = "preferredGenres")
    @Query("select p from UserProfileEntity p where p.id = :userId")
    Optional<UserProfileEntity> findWithGenresByUserId(@Param("userId") UUID userId);
}
