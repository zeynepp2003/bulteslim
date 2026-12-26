package com.bulteslim.security;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Token temizleme görevi birim testleri")
class RevokedTokenCleanupJobTest {

    private static final Instant NOW =
            Instant.parse("2026-01-01T12:00:00Z");

    @Mock
    private RevokedTokenRepository revokedTokenRepository;

    private RevokedTokenCleanupJob cleanupJob;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        cleanupJob = new RevokedTokenCleanupJob(
                revokedTokenRepository,
                clock
        );
    }

    @Test
    @DisplayName("Temizlik doğru zaman bilgisiyle çalışmalı")
    void shouldUseCurrentTime() {

        cleanupJob.cleanupExpiredTokens();

        verify(revokedTokenRepository)
                .deleteExpiredTokens(NOW);

        verifyNoMoreInteractions(revokedTokenRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 10, 100, 1000})
    @DisplayName("Farklı kayıt sayılarıyla temizlik tamamlanmalı")
    void shouldHandleDifferentDeletionCounts(int count) {

        when(revokedTokenRepository.deleteExpiredTokens(NOW))
                .thenReturn(count);

        cleanupJob.cleanupExpiredTokens();

        verify(revokedTokenRepository)
                .deleteExpiredTokens(NOW);
    }

    @Test
    @DisplayName("Temizlik görevi tekrar çalıştırılabilmeli")
    void shouldAllowRepeatedExecution() {

        when(revokedTokenRepository.deleteExpiredTokens(NOW))
                .thenReturn(5, 0);

        cleanupJob.cleanupExpiredTokens();
        cleanupJob.cleanupExpiredTokens();

        verify(revokedTokenRepository, times(2))
                .deleteExpiredTokens(NOW);
    }

    @Test
    @DisplayName("Veritabanı hataları gizlenmemeli")
    void shouldPropagateDatabaseFailure() {

        when(revokedTokenRepository.deleteExpiredTokens(NOW))
                .thenThrow(new IllegalStateException(
                        "Database unavailable"
                ));

        assertThatThrownBy(
                () -> cleanupJob.cleanupExpiredTokens()
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
}