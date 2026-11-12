package ru.coursework.gameselector.profile.web;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.profile.application.ProfileResponse;
import ru.coursework.gameselector.profile.application.ProfilePatch;
import ru.coursework.gameselector.profile.application.ProfileService;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {
    private final ProfileService profiles;
    public ProfileController(ProfileService profiles) { this.profiles = profiles; }

    @GetMapping
    ResponseEntity<ProfileResponse> get(@AuthenticationPrincipal Jwt principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(profiles.get(UUID.fromString(principal.getSubject())));
    }

    @PatchMapping
    ResponseEntity<ProfileResponse> patch(@AuthenticationPrincipal Jwt principal, @Valid @RequestBody ProfilePatch patch) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(profiles.patch(UUID.fromString(principal.getSubject()), patch));
    }
}
