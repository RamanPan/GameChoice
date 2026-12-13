package ru.coursework.gameselector.dto.response.auth;

import java.util.Set;
import java.util.UUID;
import ru.coursework.gameselector.enums.auth.RoleCode;

public record AccountResponse(UUID id, String email, Set<RoleCode> roles) {}
