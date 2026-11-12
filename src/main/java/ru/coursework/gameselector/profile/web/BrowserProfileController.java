package ru.coursework.gameselector.profile.web;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import ru.coursework.gameselector.auth.application.AuthService;
import ru.coursework.gameselector.catalog.application.CatalogReferenceService;
import ru.coursework.gameselector.profile.application.ProfileService;
import ru.coursework.gameselector.shared.application.ApiException;

@Controller
public class BrowserProfileController {
    private final ProfileService profiles;
    private final AuthService auth;
    private final CatalogReferenceService references;
    public BrowserProfileController(ProfileService profiles,AuthService auth,CatalogReferenceService references) {
        this.profiles=profiles;this.auth=auth;this.references=references;
    }
    @InitBinder("profileForm") void bind(WebDataBinder binder) {
        binder.setAllowedFields("displayName","preferredGenreIds","preferredLanguages","preferredPlatforms","cpu","gpu","ramGb","diskGb");
    }
    @GetMapping("/profile") String get(@AuthenticationPrincipal Jwt jwt,Model model) {
        UUID owner=UUID.fromString(jwt.getSubject());
        model.addAttribute("profileForm",ProfileForm.from(profiles.get(owner)));
        options(owner,model);return "profile";
    }
    @PostMapping("/profile") String save(@AuthenticationPrincipal Jwt jwt,@Valid @ModelAttribute ProfileForm profileForm,
            BindingResult errors, Model model,RedirectAttributes flash,jakarta.servlet.http.HttpServletResponse response,
            jakarta.servlet.http.HttpServletRequest request) {
        UUID owner=UUID.fromString(jwt.getSubject());
        // ExtendedServletRequestDataBinder can also expose request headers as suppressed fields.
        // Reject unexpected form/query parameters, not unrelated browser headers.
        var allowedParameters=java.util.Set.of("displayName","preferredGenreIds","preferredLanguages","preferredPlatforms",
                "cpu","gpu","ramGb","diskGb","_csrf","_preferredGenreIds","_preferredLanguages","_preferredPlatforms");
        if(request.getParameterMap().keySet().stream().anyMatch(field->!allowedParameters.contains(field))){
            errors.reject("unsupported","Недопустимые поля формы.");
        }
        if(profileForm.getDisplayName()==null || profileForm.getDisplayName().isBlank()){
            errors.rejectValue("displayName","required","Укажите отображаемое имя.");
        }
        if(!errors.hasErrors()) {
            try {profiles.patch(owner,profileForm.patch());}
            catch(ApiException error) {
                if(error.getStatus().value()!=400){throw error;}
                error.getFieldErrors().forEach((field,message)->errors.rejectValue(field,"invalid",message));
            }
        }
        if(errors.hasErrors()){response.setStatus(400);options(owner,model);return "profile";}
        flash.addFlashAttribute("flash","Профиль сохранён.");return "redirect:/profile";
    }
    private void options(UUID owner,Model model) {
        model.addAttribute("email",auth.account(owner).email());
        var languages=profiles.availableLanguages(); var platforms=profiles.availablePlatforms();
        model.addAttribute("genres",references.genres());
        var form=(ProfileForm)model.getAttribute("profileForm");
        model.addAttribute("languages",options(references.languages(),languages,form.getPreferredLanguages()));
        model.addAttribute("platforms",options(references.platforms(),platforms,form.getPreferredPlatforms()));
    }
    private java.util.List<ru.coursework.gameselector.catalog.application.ReferenceValue> options(
            java.util.List<ru.coursework.gameselector.catalog.application.ReferenceValue> values,
            java.util.Set<String> available,java.util.Set<String> selected) {
        var options=new java.util.TreeMap<String,ru.coursework.gameselector.catalog.application.ReferenceValue>();
        values.stream().filter(value->available.contains(value.code())).forEach(value->options.put(value.code(),value));
        selected.stream().filter(code->!available.contains(code)).forEach(code->options.put(code,
                new ru.coursework.gameselector.catalog.application.ReferenceValue(code,code+" — нет в каталоге; снимите выбор для сохранения")));
        return java.util.List.copyOf(options.values());
    }
}
