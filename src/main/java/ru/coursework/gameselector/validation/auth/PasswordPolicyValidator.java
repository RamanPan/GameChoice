package ru.coursework.gameselector.validation.auth;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

/** Проверяет соответствие пароля ограничениям {@link PasswordPolicy}. */
public class PasswordPolicyValidator implements ConstraintValidator<PasswordPolicy, String> {
    private boolean strong;

    @Override
    public void initialize(PasswordPolicy policy) {
        strong = policy.strong();
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true;
        }
        if (password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        if (!strong) {
            return true;
        }
        return password.length() >= 12
                && password.length() <= 64
                && password.codePoints().anyMatch(Character::isUpperCase)
                && password.codePoints().anyMatch(Character::isLowerCase)
                && password.codePoints().anyMatch(Character::isDigit)
                && password.codePoints().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c));
    }
}
