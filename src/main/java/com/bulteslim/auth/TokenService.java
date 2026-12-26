package com.bulteslim.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserResponse;

@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final long expirationSeconds;

    public TokenService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.expiration-seconds}")
            long expirationSeconds
    ) {

        if (expirationSeconds <= 0 || expirationSeconds > 3600) {
            throw new IllegalArgumentException(
                    "Token süresi 1 ile 3600 saniye arasında olmalıdır."
            );
        }

        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    public TokenResponse generateToken(AppUser user) {

        if (!user.isActive()) {
            throw new IllegalStateException(
                    "Pasif kullanıcı için token oluşturulamaz."
            );
        }

        if (user.getId() == null) {
            throw new IllegalArgumentException(
                    "Kullanıcı kimliği bulunamadı."
            );
        }

        Instant issuedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        Instant expiresAt = issuedAt.plusSeconds(
                expirationSeconds
        );

                JwtClaimsSet.Builder claimsBuilder =
                JwtClaimsSet.builder()
                        .issuer(issuer)
                        .subject(user.getId().toString())
                        .issuedAt(issuedAt)
                        .expiresAt(expiresAt)
                        .id(UUID.randomUUID().toString())
                        .claim("role", user.getRole().name());

        if (user.getPasswordVersion() != null) {
            claimsBuilder.claim(
                    "pwdv",
                    user.getPasswordVersion().toString()
            );
        }

        JwtClaimsSet claims = claimsBuilder.build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String accessToken = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return new TokenResponse(
                accessToken,
                "Bearer",
                expirationSeconds,
                UserResponse.from(user)
        );
    }
}