package com.bulteslim.user;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Parola sürümü migration entegrasyon testleri")
class PasswordVersionMigrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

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
                "Demir",
                email,
                HASH
        );
    }

    private UUID findPasswordVersion(Long userId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT password_version
                FROM users
                WHERE id = ?
                """,
                UUID.class,
                userId
        );
    }

    private void updatePasswordVersion(
            Long userId,
            UUID version
    ) {

        jdbcTemplate.update(
                """
                UPDATE users
                SET password_version = ?
                WHERE id = ?
                """,
                version,
                userId
        );
    }

    @Test
    @DisplayName("Password version sütunu mevcut olmalı")
    void shouldCreatePasswordVersionColumn() {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'users'
                AND column_name = 'password_version'
                """,
                Integer.class
        );

        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Parola sürümü UUID tipinde olmalı")
    void shouldUseUuidDataType() {

        String type = jdbcTemplate.queryForObject(
                """
                SELECT data_type
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'users'
                AND column_name = 'password_version'
                """,
                String.class
        );

        assertThat(type).isEqualTo("uuid");
    }

    @Test
    @DisplayName("Parola sürümü NULL kabul etmeli")
    void shouldAllowNullablePasswordVersion() {

        String nullable = jdbcTemplate.queryForObject(
                """
                SELECT is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'users'
                AND column_name = 'password_version'
                """,
                String.class
        );

        assertThat(nullable).isEqualTo("YES");
    }

    @Test
    @DisplayName("Yeni kullanıcı parola sürümü başlangıçta NULL olmalı")
    void shouldHaveNullVersionInitially() {

        Long id = createUser("first@example.com");

        assertThat(findPasswordVersion(id)).isNull();
    }

    @Test
    @DisplayName("Geçerli UUID kaydedilebilmeli")
    void shouldStoreValidUuid() {

        Long id = createUser("second@example.com");

        UUID version = UUID.randomUUID();

        updatePasswordVersion(id, version);

        assertThat(findPasswordVersion(id))
                .isEqualTo(version);
    }

    @Test
    @DisplayName("Parola sürümü tekrar güncellenebilmeli")
    void shouldUpdatePasswordVersion() {

        Long id = createUser("third@example.com");

        UUID firstVersion = UUID.randomUUID();
        UUID secondVersion = UUID.randomUUID();

        updatePasswordVersion(id, firstVersion);

        assertThat(findPasswordVersion(id))
                .isEqualTo(firstVersion);

        updatePasswordVersion(id, secondVersion);

        assertThat(findPasswordVersion(id))
                .isEqualTo(secondVersion)
                .isNotEqualTo(firstVersion);
    }

    @Test
    @DisplayName("Bir kullanıcının sürümü diğerini etkilememeli")
    void shouldIsolatePasswordVersions() {

        Long firstId = createUser("first@example.com");
        Long secondId = createUser("second@example.com");

        UUID version = UUID.randomUUID();

        updatePasswordVersion(firstId, version);

        assertThat(findPasswordVersion(firstId))
                .isEqualTo(version);

        assertThat(findPasswordVersion(secondId))
                .isNull();
    }

    @Test
    @DisplayName("Geçersiz UUID veritabanı tarafından reddedilmeli")
    void shouldRejectInvalidUuid() {

        Long id = createUser("invalid@example.com");

        DataAccessException exception = assertThrows(
                DataAccessException.class,
                () -> jdbcTemplate.update(
                        """
                        UPDATE users
                        SET password_version = CAST(? AS UUID)
                        WHERE id = ?
                        """,
                        "invalid-uuid",
                        id
                )
        );

        assertThat(exception.getMostSpecificCause())
                .isInstanceOf(java.sql.SQLException.class);

        java.sql.SQLException cause =
                (java.sql.SQLException)
                        exception.getMostSpecificCause();

        assertThat(cause.getSQLState()).isEqualTo("22P02");
    }

    @Test
    @DisplayName("Parola sürümü değişince diğer alanlar korunmalı")
    void shouldPreserveOtherUserFields() {

        Long id = createUser("preserve@example.com");

        updatePasswordVersion(id, UUID.randomUUID());

        String email = jdbcTemplate.queryForObject(
                "SELECT email FROM users WHERE id = ?",
                String.class,
                id
        );

        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE id = ?",
                String.class,
                id
        );

        assertThat(email).isEqualTo("preserve@example.com");
        assertThat(hash).isEqualTo(HASH);
    }

    @Test
    @DisplayName("Flyway 2.2 migration başarılı uygulanmalı")
    void shouldApplyFlywayMigrationSuccessfully() {

        Boolean success = jdbcTemplate.queryForObject(
                """
                SELECT success
                FROM flyway_schema_history
                WHERE version = '2.2'
                """,
                Boolean.class
        );

        assertThat(success).isTrue();
    }
}