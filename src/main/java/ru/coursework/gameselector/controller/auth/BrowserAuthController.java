package ru.coursework.gameselector.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import ru.coursework.gameselector.dto.request.auth.RegisterRequest;
import ru.coursework.gameselector.security.jwt.JwtCookies;

/** Обрабатывает вход и регистрацию через браузер и управляет cookie аутентификации. */
@Controller
public class BrowserAuthController {
    private final ru.coursework.gameselector.service.auth.AuthService auth;
    private final JwtCookies cookies;

    public BrowserAuthController(JwtCookies cookies, ru.coursework.gameselector.service.auth.AuthService auth) {
        this.cookies = cookies;
        this.auth = auth;
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/")
    String home(org.springframework.security.core.Authentication principal) {
        return "redirect:/games";
    }

    @GetMapping("/register")
    String register(org.springframework.ui.Model model) {
        model.addAttribute("registration", new RegisterRequest("", "", ""));
        return "register";
    }

    @PostMapping("/register")
    String register(
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.ModelAttribute("registration")
                    RegisterRequest form,
            org.springframework.validation.BindingResult errors,
            jakarta.servlet.http.HttpServletResponse response) {
        if (!errors.hasErrors()) {
            try {
                auth.register(form.email(), form.password(), form.displayName());
                return "redirect:/login?registered";
            } catch (ru.coursework.gameselector.exception.ApiException error) {
                if (error.getStatus().value() != 409) {
                    throw error;
                }
                errors.rejectValue("email", "duplicate", "Этот email уже используется.");
            }
        }
        response.setStatus(400);
        return "register";
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(HttpServletRequest request) {
        if (request.getSession(false) != null) {
            request.getSession(false).invalidate();
        }
        return ResponseEntity.status(303)
                .cacheControl(CacheControl.noStore())
                .header("Set-Cookie", cookies.clear(request))
                .header("Location", "/login")
                .build();
    }
}
