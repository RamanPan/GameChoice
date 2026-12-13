package ru.coursework.gameselector.controller.profile;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.coursework.gameselector.dto.request.profile.ProfilePatch;
import ru.coursework.gameselector.dto.response.profile.ProfileResponse;
import ru.coursework.gameselector.security.web.CurrentUserId;
import ru.coursework.gameselector.service.profile.ProfileService;

/** Предоставляет REST API для чтения и частичного обновления собственного профиля. */
@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    ResponseEntity<ProfileResponse> get(@CurrentUserId UUID owner) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(profiles.get(owner));
    }

    @PatchMapping
    ResponseEntity<ProfileResponse> patch(@CurrentUserId UUID owner, @Valid @RequestBody ProfilePatch patch) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(profiles.patch(owner, patch));
    }
}
