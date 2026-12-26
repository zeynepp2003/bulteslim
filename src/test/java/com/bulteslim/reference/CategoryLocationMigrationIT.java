package com.bulteslim.reference;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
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
class CategoryLocationMigrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private enum ReferenceTable {
        CATEGORY("categories", 100, "Test Elektronik"),
        LOCATION("locations", 150, "Test Merkezi Kütüphane");


        private final String tableName;
        private final int maxNameLength;
        private final String validName;

        ReferenceTable(
                String tableName,
                int maxNameLength,
                String validName
        ) {
            this.tableName = tableName;
            this.maxNameLength = maxNameLength;
            this.validName = validName;
        }
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldCreateTable(ReferenceTable table) {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = ?
                    AND table_type = 'BASE TABLE'
                )
                """,
                Boolean.class,
                table.tableName
        );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldInsertValidRecord(ReferenceTable table) {

        String description = "Geçerli test açıklaması";

        Long id = insertRecord(
                table,
                table.validName,
                description
        );

        String name = jdbcTemplate.queryForObject(
                "SELECT name FROM " + table.tableName
                        + " WHERE id = ?",
                String.class,
                id
        );

        String savedDescription = jdbcTemplate.queryForObject(
                "SELECT description FROM " + table.tableName
                        + " WHERE id = ?",
                String.class,
                id
        );

        assertThat(name).isEqualTo(table.validName);
        assertThat(savedDescription).isEqualTo(description);
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldGenerateIdAutomatically(ReferenceTable table) {

        Long id = insertRecord(
                table,
                table.validName,
                null
        );

        assertThat(id).isNotNull();
        assertThat(id).isPositive();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldSetActiveTrueByDefault(ReferenceTable table) {

        Long id = insertRecord(
                table,
                table.validName,
                null
        );

        Boolean active = jdbcTemplate.queryForObject(
                "SELECT is_active FROM " + table.tableName
                        + " WHERE id = ?",
                Boolean.class,
                id
        );

        assertThat(active).isTrue();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldSetCreatedAtAutomatically(ReferenceTable table) {

        Long id = insertRecord(
                table,
                table.validName,
                null
        );

        OffsetDateTime createdAt = jdbcTemplate.queryForObject(
                "SELECT created_at FROM " + table.tableName
                        + " WHERE id = ?",
                OffsetDateTime.class,
                id
        );

        assertThat(createdAt).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldAllowNullDescription(ReferenceTable table) {

        Long id = insertRecord(
                table,
                table.validName,
                null
        );

        String description = jdbcTemplate.queryForObject(
                "SELECT description FROM " + table.tableName
                        + " WHERE id = ?",
                String.class,
                id
        );

        assertThat(description).isNull();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldRejectDuplicateName(ReferenceTable table) {

        insertRecord(
                table,
                table.validName,
                "İlk kayıt"
        );

        assertDatabaseError(
                () -> insertRecord(
                        table,
                        table.validName,
                        "İkinci kayıt"
                ),
                "23505"
        );
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldAllowInactiveRecord(ReferenceTable table) {

        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO " + table.tableName
                        + " (name, is_active)"
                        + " VALUES (?, FALSE) RETURNING id",
                Long.class,
                table.validName
        );

        Boolean active = jdbcTemplate.queryForObject(
                "SELECT is_active FROM " + table.tableName
                        + " WHERE id = ?",
                Boolean.class,
                id
        );

        assertThat(active).isFalse();
    }

    @ParameterizedTest
    @EnumSource(ReferenceTable.class)
    void shouldSupportTurkishCharacters(ReferenceTable table) {

        String name = table == ReferenceTable.CATEGORY
                ? "Kişisel Eşya"
                : "Öğrenci İşleri Müdürlüğü";

        Long id = insertRecord(
                table,
                name,
                "Türkçe karakter testi"
        );

        String savedName = jdbcTemplate.queryForObject(
                "SELECT name FROM " + table.tableName
                        + " WHERE id = ?",
                String.class,
                id
        );

        assertThat(savedName).isEqualTo(name);
    }

    @ParameterizedTest
    @MethodSource("invalidNameCases")
    void shouldRejectInvalidNames(
            ReferenceTable table,
            String name,
            String expectedSqlState
    ) {

        assertDatabaseError(
                () -> insertRecord(table, name, null),
                expectedSqlState
        );
    }

    private static Stream<Arguments> invalidNameCases() {

        return Arrays.stream(ReferenceTable.values())
                .flatMap(table -> Stream.of(
                        Arguments.of(table, null, "23502"),
                        Arguments.of(table, "", "23514"),
                        Arguments.of(table, " ", "23514"),
                        Arguments.of(table, "   ", "23514"),
                        Arguments.of(table, " Test", "23514"),
                        Arguments.of(table, "Test ", "23514"),
                        Arguments.of(table, "\t", "23514"),
                        Arguments.of(table, "\n", "23514")
                ));
    }

    @ParameterizedTest
    @MethodSource("nameBoundaryCases")
    void shouldValidateNameLength(
            ReferenceTable table,
            int length,
            boolean valid
    ) {

        String name = "A".repeat(length);

        if (valid) {

            Long id = insertRecord(table, name, null);

            String savedName = jdbcTemplate.queryForObject(
                    "SELECT name FROM " + table.tableName
                            + " WHERE id = ?",
                    String.class,
                    id
            );

            assertThat(savedName).isEqualTo(name);
            assertThat(savedName).hasSize(length);

        } else {

            assertDatabaseError(
                    () -> insertRecord(table, name, null),
                    "22001"
            );
        }
    }

    private static Stream<Arguments> nameBoundaryCases() {

        return Arrays.stream(ReferenceTable.values())
                .flatMap(table -> Stream.of(
                        Arguments.of(table, 1, true),
                        Arguments.of(table, 2, true),
                        Arguments.of(
                                table,
                                table.maxNameLength - 1,
                                true
                        ),
                        Arguments.of(
                                table,
                                table.maxNameLength,
                                true
                        ),
                        Arguments.of(
                                table,
                                table.maxNameLength + 1,
                                false
                        )
                ));
    }

    @ParameterizedTest
    @MethodSource("descriptionBoundaryCases")
    void shouldValidateDescriptionLength(
            ReferenceTable table,
            int length,
            boolean valid
    ) {

        String description = "A".repeat(length);

        if (valid) {

            Long id = insertRecord(
                    table,
                    table.validName,
                    description
            );

            String savedDescription = jdbcTemplate.queryForObject(
                    "SELECT description FROM " + table.tableName
                            + " WHERE id = ?",
                    String.class,
                    id
            );

            assertThat(savedDescription).isEqualTo(description);
            assertThat(savedDescription).hasSize(length);

        } else {

            assertDatabaseError(
                    () -> insertRecord(
                            table,
                            table.validName,
                            description
                    ),
                    "22001"
            );
        }
    }

    private static Stream<Arguments> descriptionBoundaryCases() {

        return Arrays.stream(ReferenceTable.values())
                .flatMap(table -> Stream.of(
                        Arguments.of(table, 254, true),
                        Arguments.of(table, 255, true),
                        Arguments.of(table, 256, false)
                ));
    }

    private Long insertRecord(
            ReferenceTable table,
            String name,
            String description
    ) {

        return jdbcTemplate.queryForObject(
                "INSERT INTO " + table.tableName
                        + " (name, description)"
                        + " VALUES (?, ?) RETURNING id",
                Long.class,
                name,
                description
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
}