package ru.coursework.gameselector.auth.web;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import ru.coursework.gameselector.auth.application.LoginRequest;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {
    @Test
    void strengthAndBcryptByteLimitAreValidatedAndCredentialsAreRedacted() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String invalid : new String[]{"weak", "alllowercase123!", "NOLOWERCASE123!", "NoDigitsHere!!!", "Aa1!" + "é".repeat(35)}) {
                assertThat(validator.validate(new RegisterRequest("user@example.test", invalid, "User"))).isNotEmpty();
            }
            String password = "Correct-Horse-42!";
            assertThat(validator.validate(new RegisterRequest("user@example.test", password, "User"))).isEmpty();
            assertThat(new RegisterRequest("user@example.test", password, "User").toString()).doesNotContain(password);
            assertThat(new LoginRequest("user@example.test", password).toString()).doesNotContain(password);
        }
    }
}
