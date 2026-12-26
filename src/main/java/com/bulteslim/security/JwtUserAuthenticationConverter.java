package com.bulteslim.security;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

@Component
public class JwtUserAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    private final RevokedTokenRepository revokedTokenRepository;

    public JwtUserAuthenticationConverter(
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        validateToken(jwt);

        Long userId = extractUserId(jwt);

        if (revokedTokenRepository.existsByTokenId(jwt.getId())) {
            throw invalidToken();
        }

        AppUser user = userRepository.findById(userId)
                .orElseThrow(this::invalidToken);

        if (!user.isActive()) {
            throw invalidToken();
        }
                String passwordVersion =
                user.getPasswordVersion() == null
                        ? null
                        : user.getPasswordVersion().toString();

        if (!Objects.equals(
                passwordVersion,
                jwt.getClaims().get("pwdv")
        )) {
            throw invalidToken();
        }

        String authority = "ROLE_" + user.getRole().name();

        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority(authority)
        );

        var authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        UserResponse.from(user),
                        null,
                        authorities
                );

        authentication.setDetails(
                new TokenDetails(
                        jwt.getId(),
                        jwt.getExpiresAt()
                )
        );

        return authentication;
    }

    private void validateToken(Jwt jwt) {

        Instant expiration = jwt.getExpiresAt();

        if (expiration == null
                || !expiration.isAfter(Instant.now())) {
            throw invalidToken();
        }

        if (jwt.getId() == null || jwt.getId().isBlank()) {
            throw invalidToken();
        }
    }

    private Long extractUserId(Jwt jwt) {

        String subject = jwt.getSubject();

        if (subject == null || subject.isBlank()) {
            throw invalidToken();
        }

        try {
            long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw invalidToken();
            }

            return userId;

        } catch (NumberFormatException exception) {
            throw invalidToken();
        }
    }

    private InvalidBearerTokenException invalidToken() {
        return new InvalidBearerTokenException(
                "Geçersiz erişim belirteci."
        );
    }
}