package ru.coursework.gameselector.validation.catalog;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Ограничивает адреса в данных каталога схемами HTTP и HTTPS. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = HttpUrlValidator.class)
public @interface HttpUrl {
    String message() default "Must be an absolute HTTP(S) URL without credentials";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
