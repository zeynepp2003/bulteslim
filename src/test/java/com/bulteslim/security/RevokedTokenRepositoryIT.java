package com.bulteslim.security;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İptal edilen token repository entegrasyon testleri")
class RevokedTokenRepositoryIT {

    @Autowired
    private RevokedTokenRepository tokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private Long userId;

    private Instant now;

    @BeforeEach
    void setUp() {

        userId = createUser("student@example.com");

        now = Instant.parse("2026-01-01T12:00:00Z");
    }

    private Long createUser(String email) {

        AppUser user = new AppUser(
                "Zeynep",
                "Yilmaz",
                email,
                "test-password-hash"
        );

        return userRepository.saveAndFlush(user).getId();
    }

    private RevokedToken saveToken(
            Long ownerId,
            Instant expiresAt
    ) {

        RevokedToken token = new RevokedToken(
                UUID.randomUUID().toString(),
                ownerId,
                expiresAt.minusSeconds(3600),
                expiresAt
        );

        return tokenRepository.saveAndFlush(token);
    }

    private RevokedToken saveValidToken() {

        return saveToken(
                userId,
                now.plusSeconds(3600)
        );
    }

    @Test
    @DisplayName("Token veritabanına kaydedilmeli")
    void shouldSaveRevokedToken() {

        RevokedToken token = saveValidToken();

        assertThat(token.getId()).isNotNull();
        assertThat(token.getId()).isPositive();
    }

    @Test
    @DisplayName("Kaydedilen token veritabanından okunabilmeli")
    void shouldReadPersistedToken() {

        RevokedToken saved = saveValidToken();

        entityManager.clear();

        RevokedToken found = tokenRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(found.getTokenId())
                .isEqualTo(saved.getTokenId());

        assertThat(found.getUserId()).isEqualTo(userId);

        assertThat(found.getRevokedAt())
                .isEqualTo(saved.getRevokedAt());

        assertThat(found.getExpiresAt())
                .isEqualTo(saved.getExpiresAt());
    }

    @Test
    @DisplayName("Mevcut token kimliği bulunmalı")
    void shouldFindExistingTokenId() {

        RevokedToken token = saveValidToken();

        assertThat(tokenRepository.existsByTokenId(
                token.getTokenId()
        )).isTrue();
    }

    @Test
    @DisplayName("Bilinmeyen token mevcut olmamalı")
    void shouldReturnFalseForUnknownToken() {

        assertThat(tokenRepository.existsByTokenId(
                UUID.randomUUID().toString()
        )).isFalse();
    }

    @Test
    @DisplayName("Token kimliğiyle kayıt getirilebilmeli")
    void shouldFindByTokenId() {

        RevokedToken saved = saveValidToken();

        entityManager.clear();

        RevokedToken found = tokenRepository
                .findByTokenId(saved.getTokenId())
                .orElseThrow();

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("Bilinmeyen token için boş sonuç dönmeli")
    void shouldReturnEmptyForUnknownToken() {

        assertThat(tokenRepository.findByTokenId(
                UUID.randomUUID().toString()
        )).isEmpty();
    }

    @Test
    @DisplayName("Kullanıcının token sayısı doğru hesaplanmalı")
    void shouldCountTokensByUserId() {

        saveValidToken();
        saveValidToken();
        saveValidToken();

        assertThat(tokenRepository.countByUserId(userId))
                .isEqualTo(3L);
    }

    @Test
    @DisplayName("Tokenı olmayan kullanıcı için sıfır dönmeli")
    void shouldReturnZeroForUserWithoutTokens() {

        assertThat(tokenRepository.countByUserId(userId))
                .isZero();
    }

    @Test
    @DisplayName("Kullanıcıların token sayıları karışmamalı")
    void shouldCountTokensSeparately() {

        Long secondUserId = createUser("other@example.com");

        saveValidToken();
        saveValidToken();

        saveToken(secondUserId, now.plusSeconds(3600));

        assertThat(tokenRepository.countByUserId(userId))
                .isEqualTo(2L);

        assertThat(tokenRepository.countByUserId(secondUserId))
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("Mükerrer token kimliği reddedilmeli")
    void shouldRejectDuplicateTokenId() {

        RevokedToken existing = saveValidToken();

        RevokedToken duplicate = new RevokedToken(
                existing.getTokenId(),
                userId,
                now,
                now.plusSeconds(3600)
        );

        assertThatThrownBy(
                () -> tokenRepository.saveAndFlush(duplicate)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Mevcut olmayan kullanıcıya token eklenememeli")
    void shouldRejectUnknownUser() {

        assertThatThrownBy(
                () -> saveToken(
                        Long.MAX_VALUE,
                        now.plusSeconds(3600)
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Süresi dolmuş kayıtlar silinmeli")
    void shouldDeleteExpiredTokens() {

        RevokedToken expired = saveToken(
                userId,
                now.minusSeconds(60)
        );

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isEqualTo(1);

        assertThat(tokenRepository.findById(expired.getId()))
                .isEmpty();
    }

    @Test
    @DisplayName("Tam sona erme anındaki kayıt silinmeli")
    void shouldDeleteTokenAtExactExpiration() {

        RevokedToken token = saveToken(userId, now);

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isEqualTo(1);

        assertThat(tokenRepository.findById(token.getId()))
                .isEmpty();
    }

    @Test
    @DisplayName("Süresi dolmamış iptal kaydı korunmalı")
    void shouldPreserveUnexpiredToken() {

        RevokedToken token = saveToken(
                userId,
                now.plusSeconds(1)
        );

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isZero();

        assertThat(tokenRepository.findById(token.getId()))
                .isPresent();
    }

    @Test
    @DisplayName("Yalnızca süresi dolmuş kayıtlar temizlenmeli")
    void shouldDeleteOnlyExpiredTokens() {

        RevokedToken expired = saveToken(
                userId,
                now.minusSeconds(1)
        );

        RevokedToken exact = saveToken(userId, now);

        RevokedToken future = saveToken(
                userId,
                now.plusSeconds(1)
        );

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isEqualTo(2);

        assertThat(tokenRepository.findById(expired.getId()))
                .isEmpty();

        assertThat(tokenRepository.findById(exact.getId()))
                .isEmpty();

        assertThat(tokenRepository.findById(future.getId()))
                .isPresent();
    }

    @Test
    @DisplayName("Boş tabloda temizlik sıfır dönmeli")
    void shouldReturnZeroWhenTableIsEmpty() {

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isZero();
    }

    @Test
    @DisplayName("Temizlik işlemi tekrar çalıştırılabilmeli")
    void shouldBeIdempotentDuringCleanup() {

        saveToken(userId, now.minusSeconds(60));

        int firstResult =
                tokenRepository.deleteExpiredTokens(now);

        int secondResult =
                tokenRepository.deleteExpiredTokens(now);

        assertThat(firstResult).isEqualTo(1);
        assertThat(secondResult).isZero();
    }

    @Test
    @DisplayName("Temizlik farklı kullanıcıların kayıtlarını kapsamalı")
    void shouldCleanExpiredTokensForDifferentUsers() {

        Long secondUserId = createUser("other@example.com");

        saveToken(userId, now.minusSeconds(30));
        saveToken(secondUserId, now.minusSeconds(60));

        saveToken(userId, now.plusSeconds(3600));

        int deleted = tokenRepository.deleteExpiredTokens(now);

        assertThat(deleted).isEqualTo(2);

        assertThat(tokenRepository.countByUserId(userId))
                .isEqualTo(1L);

        assertThat(tokenRepository.countByUserId(secondUserId))
                .isZero();
    }

    @Test
    @DisplayName("Token temizliği kullanıcı kayıtlarını silmemeli")
    void shouldPreserveUsersDuringCleanup() {

        saveToken(userId, now.minusSeconds(60));

        tokenRepository.deleteExpiredTokens(now);

        assertThat(userRepository.existsById(userId))
                .isTrue();
    }
}