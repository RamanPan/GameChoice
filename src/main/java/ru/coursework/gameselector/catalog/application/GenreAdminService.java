package ru.coursework.gameselector.catalog.application;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreEntity;
import ru.coursework.gameselector.catalog.infrastructure.persistence.GenreRepository;
import ru.coursework.gameselector.shared.application.ApiException;

@Service
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class GenreAdminService {
    private final GenreRepository genres;
    public GenreAdminService(GenreRepository genres) { this.genres = genres; }

    @Transactional
    public GenreResponse create(@NotNull @Valid GenreCreateRequest request) {
        String name = request.name().strip();
        uniqueName(name, null);
        return response(genres.saveAndFlush(new GenreEntity(name)));
    }

    @Transactional(readOnly = true)
    public GenreResponse get(@NotNull @Positive Long id) { return response(required(id)); }

    @Transactional
    public GenreResponse update(@NotNull @Positive Long id, @NotNull @Valid GenreUpdateRequest request) {
        GenreEntity genre = required(id);
        if (genre.getVersion() != request.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Genre has changed; reload its current version");
        }
        uniqueName(request.name().strip(), id);
        genre.rename(request.name());
        genres.flush();
        return response(genre);
    }

    @Transactional
    public void delete(@NotNull @Positive Long id) {
        genres.delete(required(id));
        // FK RESTRICT is authoritative, including concurrent new references.
        genres.flush();
    }

    private GenreEntity required(Long id) {
        return genres.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "GENRE_NOT_FOUND", "Genre not found"));
    }

    private void uniqueName(String name, Long exceptId) {
        if (genres.findByNameIgnoreCase(name).filter(genre -> !genre.getId().equals(exceptId)).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Genre name already exists");
        }
    }

    private GenreResponse response(GenreEntity genre) {
        return new GenreResponse(genre.getId(), genre.getName(), genre.getVersion());
    }
}
