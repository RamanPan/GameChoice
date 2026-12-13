package ru.coursework.gameselector.security.account;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import ru.coursework.gameselector.enums.auth.RoleCode;

/** Представляет учётную запись и полномочия пользователя в Spring Security. */
public class AccountPrincipal implements UserDetails, CredentialsContainer {
    private final UUID id;
    private final String email;
    private String passwordHash;
    private final boolean enabled;
    private final Set<RoleCode> roles;

    public AccountPrincipal(UUID id, String email, String passwordHash, boolean enabled, Set<RoleCode> roles) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.enabled = enabled;
        this.roles = Set.copyOf(roles);
    }

    public UUID getId() {
        return id;
    }

    public Set<RoleCode> getRoles() {
        return roles;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList();
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    @Override
    public String toString() {
        return "AccountPrincipal[redacted]";
    }
}
