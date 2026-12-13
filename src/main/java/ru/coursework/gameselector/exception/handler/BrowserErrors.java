package ru.coursework.gameselector.exception.handler;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.coursework.gameselector.exception.ApiException;

/** Выбирает HTML-страницу ошибки и устанавливает соответствующий HTTP-статус. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@ControllerAdvice(
        assignableTypes = {
            ru.coursework.gameselector.controller.auth.BrowserAuthController.class,
            ru.coursework.gameselector.controller.profile.BrowserProfileController.class,
            ru.coursework.gameselector.controller.catalog.CatalogPages.class,
            ru.coursework.gameselector.controller.catalog.AdminCatalogPages.class,
            ru.coursework.gameselector.controller.scenario.ScenarioPages.class
        })
public class BrowserErrors {
    @ExceptionHandler({
        org.springframework.dao.DataIntegrityViolationException.class,
        org.springframework.dao.OptimisticLockingFailureException.class
    })
    String conflict(HttpServletResponse response) {
        response.setStatus(409);
        return "error/409";
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    String denied(HttpServletResponse response) {
        response.setStatus(403);
        return "error/403";
    }

    @ExceptionHandler({
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        jakarta.validation.ConstraintViolationException.class
    })
    String invalid(HttpServletResponse response) {
        response.setStatus(400);
        return "error/400";
    }

    @ExceptionHandler(ApiException.class)
    String application(ApiException error, HttpServletResponse response, Model model) {
        int status = error.getStatus().value();
        response.setStatus(status);
        model.addAttribute("fieldErrors", error.getFieldErrors());
        return "error/" + (java.util.Set.of(400, 403, 404, 409).contains(status) ? status : 500);
    }

    @ExceptionHandler(Exception.class)
    String unexpected(HttpServletResponse response) {
        response.setStatus(500);
        return "error/500";
    }
}
