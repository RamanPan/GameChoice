package ru.coursework.gameselector.validation.auth;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Задаёт требование к паролю для полей запроса, проверяемых через Bean Validation. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordPolicyValidator.class)
public @interface PasswordPolicy {
    String message() default
            "Password must have 12-64 characters, at most 72 UTF-8 bytes, upper/lower case, digit and symbol";

    boolean strong() default true;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
