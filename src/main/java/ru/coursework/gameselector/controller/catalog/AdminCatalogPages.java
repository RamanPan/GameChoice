package ru.coursework.gameselector.controller.catalog;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.coursework.gameselector.controller.binding.UtcInstantEditor;
import ru.coursework.gameselector.dto.form.catalog.GameForm;
import ru.coursework.gameselector.dto.request.catalog.GenreCreateRequest;
import ru.coursework.gameselector.dto.request.catalog.GenreUpdateRequest;
import ru.coursework.gameselector.exception.ApiException;
import ru.coursework.gameselector.mapper.catalog.GameFormMapper;
import ru.coursework.gameselector.service.catalog.CatalogReferenceService;
import ru.coursework.gameselector.service.catalog.GameAdminService;
import ru.coursework.gameselector.service.catalog.GenreAdminService;

/** Обрабатывает браузерные формы управления каталогом для администратора. */
@Controller
@RequestMapping("/admin")
public class AdminCatalogPages {
    private final GameAdminService games;
    private final GenreAdminService genres;
    private final CatalogReferenceService refs;
    private static final Set<String> GAME_FIELDS =
            Set.of(
                    "title",
                    "description",
                    "releaseYear",
                    "developer",
                    "publisher",
                    "coverUrl",
                    "sourceUrl",
                    "priceRub",
                    "playerRating",
                    "criticRating",
                    "criticRatingSource",
                    "criticRatingUpdatedAt",
                    "mainStoryHours",
                    "difficulty",
                    "diskGb",
                    "minSystemRequirements",
                    "platforms",
                    "languages",
                    "genreIds",
                    "modes",
                    "ageRating",
                    "dataSource",
                    "dataUpdatedAt",
                    "demo",
                    "version");
    private final GameFormMapper forms;

    public AdminCatalogPages(
            GameAdminService games, GenreAdminService genres, CatalogReferenceService refs, GameFormMapper forms) {
        this.games = games;
        this.genres = genres;
        this.refs = refs;
        this.forms = forms;
    }

    @InitBinder("gameForm")
    void bind(WebDataBinder binder) {
        binder.setAllowedFields(GAME_FIELDS.toArray(String[]::new));
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.registerCustomEditor(java.time.Instant.class, new UtcInstantEditor());
    }

    @GetMapping("/games/new")
    String createForm(Model model) {
        model.addAttribute("gameForm", new GameForm());
        options(model, null);
        return "catalog/form";
    }

    @GetMapping("/games/{id}/edit")
    String edit(@PathVariable Long id, Model model) {
        model.addAttribute("gameForm", forms.fromResponse(games.get(id)));
        options(model, id);
        return "catalog/form";
    }

    @PostMapping("/games")
    String create(
            @Valid @ModelAttribute GameForm gameForm,
            BindingResult errors,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes flash) {
        return save(null, gameForm, errors, model, request, response, flash);
    }

    @PostMapping("/games/{id}")
    String update(
            @PathVariable Long id,
            @Valid @ModelAttribute GameForm gameForm,
            BindingResult errors,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes flash) {
        if (request.getParameter("version") == null) {
            errors.rejectValue("version", "required", "Откройте форму заново: версия обязательна.");
        }
        return save(id, gameForm, errors, model, request, response, flash);
    }

    private String save(
            Long id,
            GameForm form,
            BindingResult errors,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes flash) {
        for (String key : request.getParameterMap().keySet()) {
            String field = key.startsWith("_") ? key.substring(1) : key;
            if (!GAME_FIELDS.contains(field) && !key.equals("_csrf")) {
                errors.reject("unsupported", "Недопустимые поля формы.");
            }
        }
        if (!errors.hasErrors()) {
            try {
                var result = id == null ? games.create(forms.toCreateRequest(form)) : games.update(id, form);
                flash.addFlashAttribute("flash", "Игра сохранена.");
                return "redirect:/games/" + result.id();
            } catch (ApiException error) {
                if (error.getStatus().value() != 400 && error.getStatus().value() != 409) {
                    throw error;
                }
                if (error.getFieldErrors().isEmpty()) {
                    errors.reject("conflict", "Запись изменилась. Откройте форму заново.");
                } else
                    error.getFieldErrors().forEach((field, message) -> errors.rejectValue(field, "invalid", message));
                response.setStatus(error.getStatus().value());
            } catch (OptimisticLockingFailureException error) {
                errors.reject("conflict", "Запись изменилась. Откройте форму заново.");
                response.setStatus(409);
            }
        }
        if (response.getStatus() < 400) {
            response.setStatus(400);
        }
        options(model, id);
        return "catalog/form";
    }

    @GetMapping("/games/{id}/delete")
    String confirm(@PathVariable Long id, Model model) {
        model.addAttribute("game", games.get(id));
        return "catalog/delete";
    }

    @PostMapping("/games/{id}/delete")
    String delete(@PathVariable Long id, RedirectAttributes flash) {
        games.delete(id);
        flash.addFlashAttribute("flash", "Игра удалена. Исторические снимки сохранены.");
        return "redirect:/admin/games";
    }

    @GetMapping("/genres")
    String genres(Model model) {
        model.addAttribute("genreForm", new GenreCreateRequest(""));
        genreOptions(model);
        return "catalog/genres";
    }

    @PostMapping("/genres")
    String createGenre(
            @Valid @ModelAttribute("genreForm") GenreCreateRequest form,
            BindingResult errors,
            Model model,
            HttpServletResponse response,
            RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                genres.create(form);
                flash.addFlashAttribute("flash", "Жанр создан.");
                return "redirect:/admin/genres";
            } catch (ApiException error) {
                if (error.getStatus().value() != 409) {
                    throw error;
                }
                response.setStatus(409);
                errors.rejectValue("name", "duplicate", "Такой жанр уже существует.");
            }
        }
        if (response.getStatus() < 400) {
            response.setStatus(400);
        }
        genreOptions(model);
        return "catalog/genres";
    }

    @PostMapping("/genres/{id}/edit")
    String rename(
            @PathVariable Long id,
            @Valid @ModelAttribute("renameForm") GenreUpdateRequest form,
            BindingResult errors,
            Model model,
            HttpServletResponse response,
            RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                genres.update(id, form);
                flash.addFlashAttribute("flash", "Жанр переименован.");
                return "redirect:/admin/genres";
            } catch (ApiException error) {
                if (error.getStatus().value() != 409) {
                    throw error;
                }
                errors.reject("conflict", "Конфликт имени или версии. Обновите страницу.");
            }
        }
        response.setStatus(errors.hasFieldErrors() ? 400 : 409);
        model.addAttribute("editingId", id);
        model.addAttribute("renameMessage", "Проверьте название и версию; при конфликте обновите страницу.");
        model.addAttribute("genreForm", new GenreCreateRequest(""));
        genreOptions(model);
        return "catalog/genres";
    }

    @PostMapping("/genres/{id}/delete")
    String deleteGenre(@PathVariable Long id, Model model, HttpServletResponse response, RedirectAttributes flash) {
        try {
            genres.delete(id);
            flash.addFlashAttribute("flash", "Жанр удалён.");
            return "redirect:/admin/genres";
        } catch (DataIntegrityViolationException error) {
            response.setStatus(409);
            model.addAttribute("errorFlash", "Жанр используется игрой, профилем или сценарием и не может быть удалён.");
            model.addAttribute("genreForm", new GenreCreateRequest(""));
            genreOptions(model);
            return "catalog/genres";
        }
    }

    private void options(Model model, Long id) {
        model.addAttribute("gameId", id);
        model.addAttribute("genres", refs.genres());
        model.addAttribute("platforms", refs.platforms());
        model.addAttribute("languages", refs.languages());
        model.addAttribute("modes", refs.modes());
        model.addAttribute("ageRatings", refs.ageRatings());
    }

    private void genreOptions(Model model) {
        model.addAttribute("genres", refs.genres());
    }
}
