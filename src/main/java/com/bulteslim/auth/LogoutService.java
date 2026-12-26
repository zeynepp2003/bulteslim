package com.bulteslim.auth;

import java.time.Instant;

import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.security.RevokedTokenRepository;
import com.bulteslim.security.TokenDetails;

@Service
public class LogoutService {

    private final RevokedTokenRepository revokedTokenRepository;

    public LogoutService(
            RevokedTokenRepository revokedTokenRepository
    ) {
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Transactional
    public void logout(
            Long userId,
            TokenDetails tokenDetails
    ) {

        Instant now = Instant.now();

        if (userId == null || userId <= 0) {
            throw invalidToken();
        }

        if (tokenDetails == null
                || tokenDetails.tokenId() == null
                || tokenDetails.tokenId().isBlank()
                || tokenDetails.tokenId().length() > 100
                || tokenDetails.tokenId().chars()
                        .anyMatch(Character::isWhitespace)) {
            throw invalidToken();
        }

        if (tokenDetails.expiresAt() == null
                || !tokenDetails.expiresAt().isAfter(now)) {
            throw invalidToken();
        }

        revokedTokenRepository.insertIfAbsent(
                tokenDetails.tokenId(),
                userId,
                now,
                tokenDetails.expiresAt()
        );
    }

    private InvalidBearerTokenException invalidToken() {

        return new InvalidBearerTokenException(
                "Geçersiz erişim belirteci."
        );
    }
}