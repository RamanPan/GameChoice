package ru.coursework.gameselector.auth.infrastructure;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.auth.application.AccountPrincipal;
import ru.coursework.gameselector.auth.application.TokenResponse;

@Component
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    public JwtTokenService(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public TokenResponse issue(AccountPrincipal account) {
        Instant issued = clock.instant();
        Instant expires = issued.plus(properties.getTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(properties.getIssuer())
                .audience(List.of(properties.getAudience())).subject(account.getId().toString())
                .issuedAt(issued).expiresAt(expires).id(UUID.randomUUID().toString())
                .claim("roles", account.getRoles().stream().map(Enum::name).sorted().toList()).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(token, "Bearer", properties.getTtl().toSeconds(), expires);
    }
}
