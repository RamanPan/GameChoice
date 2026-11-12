package ru.coursework.gameselector.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.coursework.gameselector.auth.application.validation.PasswordPolicy;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @PasswordPolicy String password,
        @NotBlank @Size(max = 100) String displayName) {
    public RegisterRequest {
        if (email != null) { email = email.strip(); }
    }
    @Override public String toString() { return "RegisterRequest[redacted]"; }
}
