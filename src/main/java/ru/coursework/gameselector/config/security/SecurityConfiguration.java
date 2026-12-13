package ru.coursework.gameselector.config.security;

import jakarta.servlet.DispatcherType;
import jakarta.validation.Validator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import ru.coursework.gameselector.exception.handler.ApiErrors;
import ru.coursework.gameselector.security.account.AccountPrincipal;
import ru.coursework.gameselector.security.account.CredentialAuthenticationProvider;
import ru.coursework.gameselector.security.jwt.CookieTokenResolver;
import ru.coursework.gameselector.security.jwt.JwtCookies;
import ru.coursework.gameselector.security.jwt.JwtTokenService;

/** Настраивает отдельные цепочки фильтров безопасности для REST API и браузерных страниц. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    AuthenticationManager authenticationManager(
            UserDetailsService details, PasswordEncoder passwords, Validator validator) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(details);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(new CredentialAuthenticationProvider(provider, validator));
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurity(HttpSecurity http, ApiErrors errors, JwtAuthenticationConverter converter)
            throws Exception {
        AuthenticationEntryPoint entry =
                (request, response, error) -> {
                    response.setHeader("WWW-Authenticate", "Bearer");
                    errors.write(
                            request,
                            response,
                            HttpStatus.UNAUTHORIZED,
                            "UNAUTHORIZED",
                            "Authentication required or token invalid");
                };
        AccessDeniedHandler denied =
                (request, response, error) ->
                        errors.write(request, response, HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
        return http.securityMatcher("/api/v1/**")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests ->
                        requests.dispatcherTypeMatchers(DispatcherType.ERROR)
                                .permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login")
                                .permitAll()
                                .requestMatchers("/api/v1/admin/**")
                                .hasRole("ADMIN")
                                .anyRequest()
                                .hasAnyRole("USER", "ADMIN"))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entry).accessDeniedHandler(denied))
                .oauth2ResourceServer(resource ->
                        resource.bearerTokenResolver(new DefaultBearerTokenResolver())
                                .authenticationEntryPoint(entry)
                                .accessDeniedHandler(denied)
                                .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain htmlSecurity(
            HttpSecurity http,
            JwtProperties properties,
            JwtCookies cookies,
            JwtTokenService tokens,
            JwtAuthenticationConverter converter,
            JwtDecoder decoder,
            AuthenticationManager authenticationManager)
            throws Exception {
        AuthenticationEntryPoint entry =
                (request, response, error) -> {
                    response.addHeader("Set-Cookie", cookies.clear(request));
                    response.sendRedirect("/login");
                };
        // The resource-server DSL exempts resolved tokens from CSRF; cookies must not be exempt.
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
        provider.setJwtAuthenticationConverter(converter);
        BearerTokenAuthenticationFilter cookieAuthentication =
                new BearerTokenAuthenticationFilter(new ProviderManager(provider));
        cookieAuthentication.setBearerTokenResolver(new CookieTokenResolver(properties.cookieName()));
        cookieAuthentication.setAuthenticationEntryPoint(entry);
        cookieAuthentication.setSecurityContextRepository(new NullSecurityContextRepository());
        return http.authenticationManager(authenticationManager)
                // Cookie JWT is authenticated on every request. An implicit SessionManagementFilter
                // would treat it as a new login and clear the session CSRF token, including on asset GETs.
                // Form login still explicitly runs its fixation/CSRF authentication strategies once.
                // IF_REQUIRED is the default; explicitly setting it requests the implicit strategy in Security 6.5.
                .sessionManagement(session -> session.requireExplicitAuthenticationStrategy(true))
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .requestCache(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests ->
                        requests.dispatcherTypeMatchers(DispatcherType.ERROR)
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/health",
                                        "/",
                                        "/login",
                                        "/register",
                                        "/assets/**",
                                        "/vendor/**",
                                        "/games",
                                        "/games/**")
                                .permitAll()
                                .requestMatchers(HttpMethod.POST, "/login", "/register")
                                .permitAll()
                                .requestMatchers("/admin/**")
                                .hasRole("ADMIN")
                                .requestMatchers(
                                        "/profile",
                                        "/games/**",
                                        "/scenarios",
                                        "/scenarios/**",
                                        "/selections",
                                        "/selections/**",
                                        "/logout")
                                .hasAnyRole("USER", "ADMIN")
                                .anyRequest()
                                .denyAll())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entry))
                .formLogin(form ->
                        form.loginPage("/login")
                                .loginProcessingUrl("/login")
                                .usernameParameter("email")
                                .successHandler((request, response, authentication) -> {
                                    var token = tokens.issue((AccountPrincipal) authentication.getPrincipal());
                                    response.addHeader("Set-Cookie", cookies.create(token.accessToken(), request));
                                    response.setHeader("Cache-Control", "no-store");
                                    response.setStatus(303);
                                    response.setHeader("Location", "/profile");
                                })
                                .failureHandler((request, response, error) -> {
                                    response.setStatus(303);
                                    response.setHeader("Location", "/login?error");
                                }))
                .addFilterAfter(cookieAuthentication, CsrfFilter.class)
                .build();
    }
}
