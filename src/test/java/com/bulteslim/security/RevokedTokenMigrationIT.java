package com.bulteslim.security;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İptal edilen JWT tablosu entegrasyon testleri")
class RevokedTokenMigrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;

    private OffsetDateTime revokedAt;

    private OffsetDateTime expiresAt;

    @BeforeEach
    void setUp() {

        userId = createUser("student@example.com");

        revokedAt = OffsetDateTime.now(ZoneOffset.UTC)
                .withNano(0);

        expiresAt = revokedAt.plusHours(1);
    }

    private Long createUser(String email) {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users
                (first_name, last_name, email, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                "Zeynep",
                "Yilmaz",
                email,
                "test-password-hash"
        );
    }

    private Long insertToken(
            String tokenId,
            Long ownerId,
            OffsetDateTime revoked,
            OffsetDateTime expires
    ) {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO revoked_tokens
                (token_id, user_id, revoked_at, expires_at)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                tokenId,
                ownerId,
                revoked,
                expires
        );
    }

    private Long insertValidToken() {

        return insertToken(
                UUID.randomUUID().toString(),
                userId,
                revokedAt,
                expiresAt
        );
    }

    private void assertDatabaseError(
            Runnable operation,
            String expectedSqlState
    ) {

        DataIntegrityViolationException exception =
                assertThrows(
                        DataIntegrityViolationException.class,
                        operation::run
                );

        assertThat(exception.getMostSpecificCause())
                .isInstanceOf(SQLException.class);

        SQLException sqlException =
                (SQLException) exception.getMostSpecificCause();

        assertThat(sqlException.getSQLState())
                .isEqualTo(expectedSqlState);
    }

    @Test
    @DisplayName("Revoked tokens tablosu oluşturulmalı")
    void shouldCreateRevokedTokensTable() {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'revoked_tokens'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Geçerli token iptal kaydı oluşturulmalı")
    void shouldInsertValidToken() {

        String tokenId = UUID.randomUUID().toString();

        Long id = insertToken(
                tokenId,
                userId,
                revokedAt,
                expiresAt
        );

        String storedTokenId = jdbcTemplate.queryForObject(
                """
                SELECT token_id
                FROM revoked_tokens
                WHERE id = ?
                """,
                String.class,
                id
        );

        assertThat(storedTokenId).isEqualTo(tokenId);
    }

    @Test
    @DisplayName("Kayıt kimliği otomatik oluşturulmalı")
    void shouldGenerateIdAutomatically() {

        Long id = insertValidToken();

        assertThat(id).isNotNull();
        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("Farklı kayıtlar farklı kimlikler almalı")
    void shouldGenerateUniqueIds() {

        Long firstId = insertValidToken();
        Long secondId = insertValidToken();

        assertThat(firstId).isNotEqualTo(secondId);
    }

    @Test
    @DisplayName("Token doğru kullanıcıyla ilişkilendirilmeli")
    void shouldAssociateTokenWithUser() {

        Long id = insertValidToken();

        Long storedUserId = jdbcTemplate.queryForObject(
                """
                SELECT user_id
                FROM revoked_tokens
                WHERE id = ?
                """,
                Long.class,
                id
        );

        assertThat(storedUserId).isEqualTo(userId);
    }

    @Test
    @DisplayName("Aynı token iki kez kaydedilememeli")
    void shouldRejectDuplicateTokenId() {

        String tokenId = UUID.randomUUID().toString();

        insertToken(tokenId, userId, revokedAt, expiresAt);

        assertDatabaseError(
                () -> insertToken(
                        tokenId,
                        userId,
                        revokedAt,
                        expiresAt
                ),
                "23505"
        );
    }

    @Test
    @DisplayName("Aynı token farklı kullanıcıya atanamamalı")
    void shouldRejectDuplicateTokenForDifferentUser() {

        Long secondUserId = createUser("other@example.com");

        String tokenId = UUID.randomUUID().toString();

        insertToken(tokenId, userId, revokedAt, expiresAt);

        assertDatabaseError(
                () -> insertToken(
                        tokenId,
                        secondUserId,
                        revokedAt,
                        expiresAt
                ),
                "23505"
        );
    }

    @Test
    @DisplayName("Bir kullanıcı birden fazla token iptal edebilmeli")
    void shouldAllowMultipleTokensForSameUser() {

        insertValidToken();
        insertValidToken();
        insertValidToken();

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM revoked_tokens
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );

        assertThat(count).isEqualTo(3L);
    }

    @Test
    @DisplayName("Null token kimliği reddedilmeli")
    void shouldRejectNullTokenId() {

        assertDatabaseError(
                () -> insertToken(
                        null,
                        userId,
                        revokedAt,
                        expiresAt
                ),
                "23502"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "   ",
            "token id",
            " token",
            "token ",
            "\t",
            "\n",
            "token\tid",
            "token\nid"
    })
    @DisplayName("Boş veya boşluk içeren token kimliği reddedilmeli")
    void shouldRejectInvalidTokenId(String tokenId) {

        assertDatabaseError(
                () -> insertToken(
                        tokenId,
                        userId,
                        revokedAt,
                        expiresAt
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 36, 99, 100})
    @DisplayName("Geçerli token kimliği uzunlukları kabul edilmeli")
    void shouldAcceptValidTokenIdLengths(int length) {

        String tokenId = "a".repeat(length);

        Long id = insertToken(
                tokenId,
                userId,
                revokedAt,
                expiresAt
        );

        Integer storedLength = jdbcTemplate.queryForObject(
                """
                SELECT char_length(token_id)
                FROM revoked_tokens
                WHERE id = ?
                """,
                Integer.class,
                id
        );

        assertThat(storedLength).isEqualTo(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {101, 150, 255})
    @DisplayName("100 karakteri aşan token kimlikleri reddedilmeli")
    void shouldRejectOversizedTokenId(int length) {

        assertDatabaseError(
                () -> insertToken(
                        "a".repeat(length),
                        userId,
                        revokedAt,
                        expiresAt
                ),
                "22001"
        );
    }

    @Test
    @DisplayName("Null kullanıcı kimliği reddedilmeli")
    void shouldRejectNullUserId() {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        null,
                        revokedAt,
                        expiresAt
                ),
                "23502"
        );
    }

    @Test
    @DisplayName("Mevcut olmayan kullanıcı reddedilmeli")
    void shouldRejectUnknownUser() {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        Long.MAX_VALUE,
                        revokedAt,
                        expiresAt
                ),
                "23503"
        );
    }

    @Test
    @DisplayName("Null iptal zamanı reddedilmeli")
    void shouldRejectNullRevokedAt() {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        userId,
                        null,
                        expiresAt
                ),
                "23502"
        );
    }

    @Test
    @DisplayName("Null sona erme zamanı reddedilmeli")
    void shouldRejectNullExpiresAt() {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        userId,
                        revokedAt,
                        null
                ),
                "23502"
        );
    }

    @Test
    @DisplayName("İptal zamanı varsayılan olarak atanmalı")
    void shouldAssignDefaultRevocationTime() {

        Boolean correctTime = jdbcTemplate.queryForObject(
                """
                INSERT INTO revoked_tokens
                (token_id, user_id, expires_at)
                VALUES (?, ?, CURRENT_TIMESTAMP + INTERVAL '1 hour')
                RETURNING revoked_at = CURRENT_TIMESTAMP
                """,
                Boolean.class,
                UUID.randomUUID().toString(),
                userId
        );

        assertThat(correctTime).isTrue();
    }

    @Test
    @DisplayName("Eşit iptal ve sona erme zamanı reddedilmeli")
    void shouldRejectEqualTimestamps() {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        userId,
                        revokedAt,
                        revokedAt
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 60, 3600, 86400})
    @DisplayName("İptalden önceki sona erme zamanı reddedilmeli")
    void shouldRejectEarlierExpiration(int seconds) {

        assertDatabaseError(
                () -> insertToken(
                        UUID.randomUUID().toString(),
                        userId,
                        revokedAt,
                        revokedAt.minusSeconds(seconds)
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Bir saniye sonraki sona erme zamanı kabul edilmeli")
    void shouldAcceptExpirationOneSecondLater() {

        Long id = insertToken(
                UUID.randomUUID().toString(),
                userId,
                revokedAt,
                revokedAt.plusSeconds(1)
        );

        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("İlişkili kullanıcı doğrudan silinememeli")
    void shouldPreventDeletingReferencedUser() {

        insertValidToken();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        "DELETE FROM users WHERE id = ?",
                        userId
                ),
                "23503"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "idx_revoked_tokens_user_id",
            "idx_revoked_tokens_expires_at"
    })
    @DisplayName("Gerekli indeksler oluşturulmalı")
    void shouldCreateRequiredIndexes(String indexName) {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                    AND tablename = 'revoked_tokens'
                    AND indexname = ?
                )
                """,
                Boolean.class,
                indexName
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("JWT tamamını saklayan bir sütun bulunmamalı")
    void shouldContainOnlyExpectedColumns() {

        var columns = jdbcTemplate.queryForList(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'revoked_tokens'
                """,
                String.class
        );

        assertThat(columns).containsExactlyInAnyOrder(
                "id",
                "token_id",
                "user_id",
                "revoked_at",
                "expires_at"
        );
    }
}