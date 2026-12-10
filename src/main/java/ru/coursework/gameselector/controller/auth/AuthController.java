package ru.coursework.gameselector.controller.auth;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.dto.request.auth.LoginRequest;
import ru.coursework.gameselector.dto.request.auth.RegisterRequest;
import ru.coursework.gameselector.dto.response.auth.AccountResponse;
import ru.coursework.gameselector.dto.response.auth.TokenResponse;
import ru.coursework.gameselector.service.auth.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    ResponseEntity<AccountResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(auth.register(request.email(), request.password(), request.displayName()));
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(auth.login(request.email(), request.password()));
    }

    /** No server revocation: the client discards its Bearer token, valid until expiry. */
    @PostMapping("/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
