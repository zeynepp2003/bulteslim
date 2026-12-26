package com.bulteslim.security;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Token temizleme görevi entegrasyon testleri")
class RevokedTokenCleanupJobIT {

    @Autowired
    private RevokedTokenRepository tokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RevokedTokenCleanupJob scheduledJob;

    private RevokedTokenCleanupJob cleanupJob;

    private Long userId;

    private Instant now;

    @BeforeEach
    void setUp() {

        AppUser user = new AppUser(
                "Zeynep",
                "Yilmaz",
                "cleanup@example.com",
                "test-password-hash"
        );

        userId = userRepository.saveAndFlush(user).getId();

        now = Instant.parse("2026-01-01T12:00:00Z");

        cleanupJob = new RevokedTokenCleanupJob(
                tokenRepository,
                Clock.fixed(now, ZoneOffset.UTC)
        );
    }

    private RevokedToken saveToken(Instant expiration) {

        RevokedToken token = new RevokedToken(
                UUID.randomUUID().toString(),
                userId,
                expiration.minusSeconds(3600),
                expiration
        );

        return tokenRepository.saveAndFlush(token);
    }

    @Test
    @DisplayName("Temizlik görevi Spring tarafından oluşturulmalı")
    void shouldCreateScheduledJob() {

        assertThat(scheduledJob).isNotNull();
    }

    @Test
    @DisplayName("Süresi dolmuş kayıt temizlenmeli")
    void shouldDeleteExpiredToken() {

        RevokedToken token = saveToken(now.minusSeconds(1));

        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.findById(token.getId()))
                .isEmpty();
    }

    @Test
    @DisplayName("Süresi dolmamış iptal kaydı korunmalı")
    void shouldPreserveUnexpiredToken() {

        RevokedToken token = saveToken(now.plusSeconds(1));

        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.findById(token.getId()))
                .isPresent();
    }

    @Test
    @DisplayName("Tam sona erme anındaki kayıt temizlenmeli")
    void shouldDeleteTokenAtExactExpiration() {

        RevokedToken token = saveToken(now);

        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.findById(token.getId()))
                .isEmpty();
    }

    @Test
    @DisplayName("Yalnızca süresi dolan kayıtlar temizlenmeli")
    void shouldDeleteOnlyExpiredTokens() {

        RevokedToken expired = saveToken(now.minusSeconds(60));

        RevokedToken exact = saveToken(now);

        RevokedToken future = saveToken(now.plusSeconds(3600));

        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.findById(expired.getId()))
                .isEmpty();

        assertThat(tokenRepository.findById(exact.getId()))
                .isEmpty();

        assertThat(tokenRepository.findById(future.getId()))
                .isPresent();

        assertThat(tokenRepository.countByUserId(userId))
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("Boş tabloda temizlik hata vermemeli")
    void shouldHandleEmptyTable() {

        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.count()).isZero();
    }

    @Test
    @DisplayName("Tekrarlanan temizlik tutarlı sonuç vermeli")
    void shouldSupportRepeatedCleanup() {

        saveToken(now.minusSeconds(100));

        RevokedToken future = saveToken(now.plusSeconds(600));

        cleanupJob.cleanupExpiredTokens();
        cleanupJob.cleanupExpiredTokens();

        assertThat(tokenRepository.countByUserId(userId))
                .isEqualTo(1L);

        assertThat(tokenRepository.findById(future.getId()))
                .isPresent();
    }

    @Test
    @DisplayName("Temizlik kullanıcı hesabını etkilememeli")
    void shouldPreserveUserAccount() {

        saveToken(now.minusSeconds(10));

        cleanupJob.cleanupExpiredTokens();

        assertThat(userRepository.existsById(userId))
                .isTrue();
    }
}