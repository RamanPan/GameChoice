package ru.coursework.gameselector.shared.web;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;

@ControllerAdvice(assignableTypes={ru.coursework.gameselector.auth.web.BrowserAuthController.class,
        ru.coursework.gameselector.profile.web.BrowserProfileController.class,
        ru.coursework.gameselector.catalog.web.CatalogPages.class,ru.coursework.gameselector.catalog.web.AdminCatalogPages.class,
        ru.coursework.gameselector.scenario.web.ScenarioPages.class})
public class BrowserViews {
    @ModelAttribute void navigation(Model model) {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        boolean signed=auth!=null && auth.isAuthenticated()
                && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);
        model.addAttribute("signedIn",signed);
        model.addAttribute("isAdmin",signed && auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")));
    }
    @org.springframework.context.annotation.Configuration
    static class CacheConfiguration implements WebMvcConfigurer {
        @Override public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new HandlerInterceptor(){
                @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler){
                    if(!request.getRequestURI().startsWith("/api/")&&!request.getRequestURI().startsWith("/assets/")
                            &&!request.getRequestURI().startsWith("/vendor/")){response.setHeader("Cache-Control","no-store");}
                    return true;
                }
            });
        }
    }
}
