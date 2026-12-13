package ru.coursework.gameselector.controller.view;

import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/** Добавляет в модель страниц признаки входа в систему и наличия прав администратора. */
@ControllerAdvice(
        assignableTypes = {
            ru.coursework.gameselector.controller.auth.BrowserAuthController.class,
            ru.coursework.gameselector.controller.profile.BrowserProfileController.class,
            ru.coursework.gameselector.controller.catalog.CatalogPages.class,
            ru.coursework.gameselector.controller.catalog.AdminCatalogPages.class,
            ru.coursework.gameselector.controller.scenario.ScenarioPages.class
        })
public class BrowserViews {
    @ModelAttribute
    void navigation(Model model) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        boolean signed =
                auth != null
                        && auth.isAuthenticated()
                        && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);
        model.addAttribute("signedIn", signed);
        model.addAttribute(
                "isAdmin",
                signed && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    /** Определяет правила кэширования ответов для браузера. */
    @org.springframework.context.annotation.Configuration
    static class CacheConfiguration implements WebMvcConfigurer {
        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(
                    new HandlerInterceptor() {
                        @Override
                        public boolean preHandle(
                                HttpServletRequest request, HttpServletResponse response, Object handler) {
                            if (!request.getRequestURI().startsWith("/api/")
                                    && !request.getRequestURI().startsWith("/assets/")
                                    && !request.getRequestURI().startsWith("/vendor/")) {
                                response.setHeader("Cache-Control", "no-store");
                            }
                            return true;
                        }
                    });
        }
    }
}
