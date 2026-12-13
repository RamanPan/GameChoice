package ru.coursework.gameselector.security.account;

import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.gameselector.repository.auth.UserRepository;

/** Загружает учётную запись и её роли для аутентификации Spring Security. */
@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public AccountUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        var user =
                users.findByNormalizedEmail(email.strip().toLowerCase(Locale.ROOT))
                        .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return new AccountPrincipal(
                user.getId(),
                user.getNormalizedEmail(),
                user.getPasswordHash(),
                user.isEnabled(),
                user.getRoles().stream().map(role -> role.getCode()).collect(Collectors.toSet()));
    }
}
