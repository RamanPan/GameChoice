package ru.coursework.gameselector.auth.application;

import java.util.Set;
import java.util.UUID;
import ru.coursework.gameselector.auth.domain.RoleCode;

public record AccountResponse(UUID id, String email, Set<RoleCode> roles) {
}
