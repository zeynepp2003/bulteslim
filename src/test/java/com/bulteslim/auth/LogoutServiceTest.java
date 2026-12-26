package com.bulteslim.auth;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import com.bulteslim.security.RevokedTokenRepository;
import com.bulteslim.security.TokenDetails;

@ExtendWith(MockitoExtension.class)
@DisplayName("Oturum sonlandırma servisi birim testleri")
class LogoutServiceTest {

    private static final Long USER_ID = 1L;

    private static final String TOKEN_ID = "test-token-id";

    @Mock
    private RevokedTokenRepository revokedTokenRepository;

    private LogoutService logoutService;

    private Instant expiresAt;

    private TokenDetails tokenDetails;

    @BeforeEach
    void setUp() {

        logoutService = new LogoutService(
                revokedTokenRepository
        );

        expiresAt = Instant.now().plusSeconds(3600);

        tokenDetails = new TokenDetails(
                TOKEN_ID,
                expiresAt
        );
    }

    @Test
    @DisplayName("Geçerli token iptal edilmeli")
    void shouldRevokeValidToken() {

        logoutService.logout(USER_ID, tokenDetails);

        verify(revokedTokenRepository).insertIfAbsent(
                eq(TOKEN_ID),
                eq(USER_ID),
                any(Instant.class),
                eq(expiresAt)
        );
    }

    @Test
    @DisplayName("İptal zamanı doğru kaydedilmeli")
    void shouldRecordCorrectRevocationTime() {

        Instant before = Instant.now();

        logoutService.logout(USER_ID, tokenDetails);

        Instant after = Instant.now();

        ArgumentCaptor<Instant> captor =
                ArgumentCaptor.forClass(Instant.class);

        verify(revokedTokenRepository).insertIfAbsent(
                eq(TOKEN_ID),
                eq(USER_ID),
                captor.capture(),
                eq(expiresAt)
        );

        assertThat(captor.getValue())
                .isBetween(before, after);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidUserId(Long userId) {

        assertThatThrownBy(
                () -> logoutService.logout(userId, tokenDetails)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @Test
    @DisplayName("Null token bilgisi reddedilmeli")
    void shouldRejectNullTokenDetails() {

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, null)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "   ",
            "token id",
            " token",
            "token ",
            "\t",
            "\n",
            "token\tid"
    })
    @DisplayName("Geçersiz token kimliği reddedilmeli")
    void shouldRejectInvalidTokenId(String tokenId) {

        TokenDetails details = new TokenDetails(
                tokenId,
                expiresAt
        );

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, details)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = {101, 150, 255})
    @DisplayName("Uzun token kimlikleri reddedilmeli")
    void shouldRejectOversizedTokenId(int length) {

        TokenDetails details = new TokenDetails(
                "a".repeat(length),
                expiresAt
        );

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, details)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 36, 99, 100})
    @DisplayName("Geçerli token uzunlukları kabul edilmeli")
    void shouldAcceptValidTokenLengths(int length) {

        String tokenId = "a".repeat(length);

        TokenDetails details = new TokenDetails(
                tokenId,
                expiresAt
        );

        logoutService.logout(USER_ID, details);

        verify(revokedTokenRepository).insertIfAbsent(
                eq(tokenId),
                eq(USER_ID),
                any(Instant.class),
                eq(expiresAt)
        );
    }

    @Test
    @DisplayName("Sona erme zamanı olmayan token reddedilmeli")
    void shouldRejectNullExpiration() {

        TokenDetails details = new TokenDetails(
                TOKEN_ID,
                null
        );

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, details)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 60L, 3600L})
    @DisplayName("Süresi dolmuş token reddedilmeli")
    void shouldRejectExpiredToken(long seconds) {

        TokenDetails details = new TokenDetails(
                TOKEN_ID,
                Instant.now().minusSeconds(seconds)
        );

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, details)
        ).isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(revokedTokenRepository);
    }

    @Test
    @DisplayName("Mükerrer iptal kaydı hata oluşturmamalı")
    void shouldHandleDuplicateRevocation() {

        when(revokedTokenRepository.insertIfAbsent(
                eq(TOKEN_ID),
                eq(USER_ID),
                any(Instant.class),
                eq(expiresAt)
        )).thenReturn(0);

        logoutService.logout(USER_ID, tokenDetails);

        verify(revokedTokenRepository).insertIfAbsent(
                eq(TOKEN_ID),
                eq(USER_ID),
                any(Instant.class),
                eq(expiresAt)
        );
    }

    @Test
    @DisplayName("Veritabanı hatası gizlenmemeli")
    void shouldPropagateDatabaseFailure() {

        when(revokedTokenRepository.insertIfAbsent(
                eq(TOKEN_ID),
                eq(USER_ID),
                any(Instant.class),
                eq(expiresAt)
        )).thenThrow(
                new IllegalStateException("Database unavailable")
        );

        assertThatThrownBy(
                () -> logoutService.logout(USER_ID, tokenDetails)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
}