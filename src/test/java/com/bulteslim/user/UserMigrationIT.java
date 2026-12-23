package com.bulteslim.user;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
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
class UserMigrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String VALID_EMAIL =
            "student@example.com";

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private Long insertUser(
            String firstName,
            String lastName,
            String email,
            String passwordHash
    ) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users
                (first_name, last_name, email, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                firstName,
                lastName,
                email,
                passwordHash
        );
    }

    private Long createValidUser() {
        return insertUser(
                "Zeynep",
                "Yilmaz",
                VALID_EMAIL,
                HASH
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
    void shouldCreateUsersTable() {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'users'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    @Test
    void shouldInsertValidUser() {

        Long id = createValidUser();

        String email = jdbcTemplate.queryForObject(
                "SELECT email FROM users WHERE id = ?",
                String.class,
                id
        );

        assertThat(email).isEqualTo(VALID_EMAIL);
    }

    @Test
    void shouldGenerateUserIdAutomatically() {

        Long id = createValidUser();

        assertThat(id).isNotNull();
        assertThat(id).isPositive();
    }

    @Test
    void shouldAssignStudentRoleByDefault() {

        Long id = createValidUser();

        String role = jdbcTemplate.queryForObject(
                "SELECT role FROM users WHERE id = ?",
                String.class,
                id
        );

        assertThat(role).isEqualTo("STUDENT");
    }

    @Test
    void shouldActivateUserByDefault() {

        Long id = createValidUser();

        Boolean active = jdbcTemplate.queryForObject(
                "SELECT is_active FROM users WHERE id = ?",
                Boolean.class,
                id
        );

        assertThat(active).isTrue();
    }

    @Test
    void shouldRejectDuplicateEmail() {

        createValidUser();

        assertDatabaseError(
                () -> insertUser(
                        "Ahmet",
                        "Demir",
                        VALID_EMAIL,
                        HASH
                ),
                "23505"
        );
    }

    @Test
    void shouldRejectInvalidRole() {

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO users
                        (first_name, last_name, email,
                         password_hash, role)
                        VALUES (?, ?, ?, ?, ?)
                        """,
                        "Zeynep",
                        "Yilmaz",
                        VALID_EMAIL,
                        HASH,
                        "MANAGER"
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "A", "  ", " Ali", "Ali ", "\t"
    })
    void shouldRejectInvalidFirstName(String firstName) {

        assertDatabaseError(
                () -> insertUser(
                        firstName,
                        "Yilmaz",
                        VALID_EMAIL,
                        HASH
                ),
                firstName == null ? "23502" : "23514"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "A", "  ", " Demir", "Demir ", "\t"
    })
    void shouldRejectInvalidLastName(String lastName) {

        assertDatabaseError(
                () -> insertUser(
                        "Zeynep",
                        lastName,
                        VALID_EMAIL,
                        HASH
                ),
                lastName == null ? "23502" : "23514"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "STUDENT@example.com",
            "student @example.com",
            " student@example.com",
            "student@example.com "
    })
    void shouldRejectInvalidEmail(String email) {

        assertDatabaseError(
                () -> insertUser(
                        "Zeynep",
                        "Yilmaz",
                        email,
                        HASH
                ),
                email == null ? "23502" : "23514"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void shouldRejectEmptyPasswordHash(String passwordHash) {

        assertDatabaseError(
                () -> insertUser(
                        "Zeynep",
                        "Yilmaz",
                        VALID_EMAIL,
                        passwordHash
                ),
                passwordHash == null ? "23502" : "23514"
        );
    }

    @Test
    void shouldSetTimestampsAutomatically() {

        Long id = createValidUser();

        Boolean timestampsExist = jdbcTemplate.queryForObject(
                """
                SELECT created_at IS NOT NULL
                AND updated_at IS NOT NULL
                FROM users
                WHERE id = ?
                """,
                Boolean.class,
                id
        );

        assertThat(timestampsExist).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 49, 50, 51})
    void shouldValidateFirstNameLength(int length) {

        String firstName = "A".repeat(length);

        if (length < 2 || length > 50) {

            assertDatabaseError(
                    () -> insertUser(
                            firstName,
                            "Yilmaz",
                            VALID_EMAIL,
                            HASH
                    ),
                    length > 50 ? "22001" : "23514"
            );

        } else {

            Long id = insertUser(
                    firstName,
                    "Yilmaz",
                    VALID_EMAIL,
                    HASH
            );

            assertThat(id).isPositive();
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 49, 50, 51})
    void shouldValidateLastNameLength(int length) {

        String lastName = "B".repeat(length);

        if (length < 2 || length > 50) {

            assertDatabaseError(
                    () -> insertUser(
                            "Zeynep",
                            lastName,
                            VALID_EMAIL,
                            HASH
                    ),
                    length > 50 ? "22001" : "23514"
            );

        } else {

            Long id = insertUser(
                    "Zeynep",
                    lastName,
                    VALID_EMAIL,
                    HASH
            );

            assertThat(id).isPositive();
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {149, 150, 151})
    void shouldValidateEmailLength(int length) {

        String email = "a".repeat(60)
                + "@"
                + "b".repeat(40)
                + "."
                + "c".repeat(length - 106)
                + ".com";

        assertThat(email).hasSize(length);

        if (length > 150) {

            assertDatabaseError(
                    () -> insertUser(
                            "Zeynep",
                            "Yilmaz",
                            email,
                            HASH
                    ),
                    "22001"
            );

        } else {

            Long id = insertUser(
                    "Zeynep",
                    "Yilmaz",
                    email,
                    HASH
            );

            assertThat(id).isPositive();
        }
    }
}