package ru.coursework.gameselector.repository.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.coursework.gameselector.entity.auth.RoleEntity;
import ru.coursework.gameselector.enums.auth.RoleCode;

public interface RoleRepository extends JpaRepository<RoleEntity, RoleCode> {}
