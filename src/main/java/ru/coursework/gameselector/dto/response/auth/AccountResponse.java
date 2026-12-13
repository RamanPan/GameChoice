package ru.coursework.gameselector.dto.response.auth;

import java.util.Set;
import java.util.UUID;
import ru.coursework.gameselector.enums.auth.RoleCode;

/** Передаёт открытые для владельца сведения об учётной записи. */
public record AccountResponse(UUID id, String email, Set<RoleCode> roles) {}
