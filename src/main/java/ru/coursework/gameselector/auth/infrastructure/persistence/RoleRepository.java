package ru.coursework.gameselector.auth.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.auth.domain.RoleCode;

public interface RoleRepository extends JpaRepository<RoleEntity, RoleCode> {
}
