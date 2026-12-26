package com.bulteslim.security;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "revoked_tokens")
public class RevokedToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_id", nullable = false,
            unique = true, length = 100, updatable = false)
    private String tokenId;

    @Column(name = "user_id", nullable = false,
            updatable = false)
    private Long userId;

    @Column(name = "revoked_at", nullable = false,
            updatable = false)
    private Instant revokedAt;

    @Column(name = "expires_at", nullable = false,
            updatable = false)
    private Instant expiresAt;

    protected RevokedToken() {
        // JPA tarafından kullanılır.
    }

    public RevokedToken(
            String tokenId,
            Long userId,
            Instant revokedAt,
            Instant expiresAt
    ) {

        if (tokenId == null || tokenId.isBlank()
                || tokenId.length() > 100
                || tokenId.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException(
                    "Geçersiz token kimliği."
            );
        }

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Geçersiz kullanıcı kimliği."
            );
        }

        if (revokedAt == null || expiresAt == null) {
            throw new IllegalArgumentException(
                    "Zaman bilgileri boş olamaz."
            );
        }

        if (!expiresAt.isAfter(revokedAt)) {
            throw new IllegalArgumentException(
                    "Son kullanma zamanı iptal zamanından sonra olmalıdır."
            );
        }

        this.tokenId = tokenId;
        this.userId = userId;
        this.revokedAt = revokedAt;
        this.expiresAt = expiresAt;
    }

    public Long getId() {
        return id;
    }

    public String getTokenId() {
        return tokenId;
    }

    public Long getUserId() {
        return userId;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(Instant currentTime) {

        if (currentTime == null) {
            throw new IllegalArgumentException(
                    "Kontrol zamanı boş olamaz."
            );
        }

        return !expiresAt.isAfter(currentTime);
    }
}