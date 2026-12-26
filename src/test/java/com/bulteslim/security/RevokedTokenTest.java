package com.bulteslim.security;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("İptal edilen token birim testleri")
class RevokedTokenTest {

    private static final String TOKEN_ID = "test-token-id";

    private static final Long USER_ID = 1L;

    private Instant revokedAt;
    private Instant expiresAt;

    @BeforeEach
    void setUp() {

        revokedAt = Instant.parse("2026-01-01T10:00:00Z");

        expiresAt = revokedAt.plusSeconds(3600);
    }

    private RevokedToken createToken() {

        return new RevokedToken(
                TOKEN_ID,
                USER_ID,
                revokedAt,
                expiresAt
        );
    }

    @Test
    @DisplayName("Geçerli token iptal kaydı oluşturulmalı")
    void shouldCreateValidRevokedToken() {

        RevokedToken token = createToken();

        assertThat(token.getId()).isNull();
        assertThat(token.getTokenId()).isEqualTo(TOKEN_ID);
        assertThat(token.getUserId()).isEqualTo(USER_ID);
        assertThat(token.getRevokedAt()).isEqualTo(revokedAt);
        assertThat(token.getExpiresAt()).isEqualTo(expiresAt);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "   ",
            "\t",
            "\n",
            "token id",
            " token",
            "token ",
            "token\tid",
            "token\nid"
    })
    @DisplayName("Geçersiz token kimlikleri reddedilmeli")
    void shouldRejectInvalidTokenId(String tokenId) {

        assertThatThrownBy(() -> new RevokedToken(
                tokenId,
                USER_ID,
                revokedAt,
                expiresAt
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Geçersiz token kimliği.");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 36, 99, 100})
    @DisplayName("Geçerli token uzunlukları kabul edilmeli")
    void shouldAcceptValidTokenLengths(int length) {

        String tokenId = "a".repeat(length);

        RevokedToken token = new RevokedToken(
                tokenId,
                USER_ID,
                revokedAt,
                expiresAt
        );

        assertThat(token.getTokenId()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {101, 150, 255})
    @DisplayName("100 karakterden uzun token kimliği reddedilmeli")
    void shouldRejectOversizedTokenId(int length) {

        assertThatThrownBy(() -> new RevokedToken(
                "a".repeat(length),
                USER_ID,
                revokedAt,
                expiresAt
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, -100L, Long.MIN_VALUE})
    @DisplayName("Geçersiz kullanıcı kimlikleri reddedilmeli")
    void shouldRejectInvalidUserId(Long userId) {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                userId,
                revokedAt,
                expiresAt
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Geçersiz kullanıcı kimliği.");
    }

    @Test
    @DisplayName("Null iptal zamanı reddedilmeli")
    void shouldRejectNullRevokedAt() {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                USER_ID,
                null,
                expiresAt
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Null sona erme zamanı reddedilmeli")
    void shouldRejectNullExpiresAt() {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                USER_ID,
                revokedAt,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Her iki zamanın null olması reddedilmeli")
    void shouldRejectBothNullTimestamps() {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                USER_ID,
                null,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Eşit zaman değerleri reddedilmeli")
    void shouldRejectEqualTimestamps() {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                USER_ID,
                revokedAt,
                revokedAt
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 60L, 3600L, 86400L})
    @DisplayName("İptalden önceki sona erme zamanı reddedilmeli")
    void shouldRejectEarlierExpiration(long seconds) {

        assertThatThrownBy(() -> new RevokedToken(
                TOKEN_ID,
                USER_ID,
                revokedAt,
                revokedAt.minusSeconds(seconds)
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Süresi dolmamış token kaydı tespit edilmeli")
    void shouldReturnFalseBeforeExpiration() {

        RevokedToken token = createToken();

        assertThat(token.isExpired(
                expiresAt.minusSeconds(1)
        )).isFalse();
    }

    @Test
    @DisplayName("Tam sona erme anında süre dolmuş olmalı")
    void shouldReturnTrueAtExpiration() {

        RevokedToken token = createToken();

        assertThat(token.isExpired(expiresAt)).isTrue();
    }

    @Test
    @DisplayName("Sona erme zamanından sonra süre dolmuş olmalı")
    void shouldReturnTrueAfterExpiration() {

        RevokedToken token = createToken();

        assertThat(token.isExpired(
                expiresAt.plusSeconds(1)
        )).isTrue();
    }

    @Test
    @DisplayName("Null kontrol zamanı reddedilmeli")
    void shouldRejectNullCurrentTime() {

        RevokedToken token = createToken();

        assertThatThrownBy(() -> token.isExpired(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Kontrol zamanı boş olamaz.");
    }
}