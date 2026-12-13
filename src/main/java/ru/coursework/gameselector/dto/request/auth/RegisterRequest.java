package ru.coursework.gameselector.dto.request.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.coursework.gameselector.validation.auth.PasswordPolicy;

/** Содержит адрес электронной почты, пароль и отображаемое имя нового пользователя. */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @PasswordPolicy String password,
        @NotBlank @Size(max = 100) String displayName) {
    public RegisterRequest {
        if (email != null) {
            email = email.strip();
        }
    }

    @Override
    public String toString() {
        return "RegisterRequest[redacted]";
    }
}
