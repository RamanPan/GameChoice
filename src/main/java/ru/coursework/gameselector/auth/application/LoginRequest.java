package ru.coursework.gameselector.auth.application;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.coursework.gameselector.auth.application.validation.PasswordPolicy;

public record LoginRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(max = 72) @PasswordPolicy(strong = false, message = "Invalid password length") String password) {
    public LoginRequest {
        if (email != null) { email = email.strip(); }
    }
    @Override public String toString() { return "LoginRequest[redacted]"; }
}
