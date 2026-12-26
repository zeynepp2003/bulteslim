package com.bulteslim.audit;

import java.sql.SQLException;
import java.time.OffsetDateTime;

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
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Denetim kayıtları migration entegrasyon testleri")
class AuditLogMigrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long actorId;

    @BeforeEach
    void setUp() {

        actorId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users
                    (first_name, last_name, email,
                     password_hash, role)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                "Zeynep",
                "Demir",
                "auditadmin@example.com",
                "test-password-hash",
                "ADMIN"
        );
    }

    private Long insertLog(
            Long actor,
            String action,
            String entityType,
            Long entityId,
            String oldValue,
            String newValue,
            String description
    ) {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO audit_logs
                    (actor_id, action, entity_type,
                     entity_id, old_value, new_value,
                     description)
                VALUES (?, ?, ?, ?, CAST(? AS JSONB),
                        CAST(? AS JSONB), ?)
                RETURNING id
                """,
                Long.class,
                actor,
                action,
                entityType,
                entityId,
                oldValue,
                newValue,
                description
        );
    }

    private Long insertValidLog() {

        return insertLog(
                actorId,
                "USER_ROLE_CHANGED",
                "USER",
                10L,
                "{\"role\":\"STUDENT\"}",
                "{\"role\":\"STAFF\"}",
                "Kullanıcı rolü değiştirildi."
        );
    }

    private void assertDatabaseError(
            Runnable operation,
            String expectedSqlState
    ) {

        DataAccessException exception = assertThrows(
                DataAccessException.class,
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
    @DisplayName("Audit logs tablosu oluşturulmalı")
    void shouldCreateAuditLogsTable() {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'audit_logs'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Flyway 2.3 migration başarılı uygulanmalı")
    void shouldApplyAuditMigration() {

        Boolean success = jdbcTemplate.queryForObject(
                """
                SELECT success
                FROM flyway_schema_history
                WHERE version = '2.3'
                """,
                Boolean.class
        );

        assertThat(success).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "id",
            "actor_id",
            "action",
            "entity_type",
            "entity_id",
            "old_value",
            "new_value",
            "description",
            "created_at"
    })
    @DisplayName("Gerekli sütunlar mevcut olmalı")
    void shouldContainRequiredColumns(String column) {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'audit_logs'
                AND column_name = ?
                """,
                Integer.class,
                column
        );

        assertThat(count).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"old_value", "new_value"})
    @DisplayName("Eski ve yeni değerler JSONB olmalı")
    void shouldUseJsonbColumns(String column) {

        String type = jdbcTemplate.queryForObject(
                """
                SELECT data_type
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'audit_logs'
                AND column_name = ?
                """,
                String.class,
                column
        );

        assertThat(type).isEqualTo("jsonb");
    }

    @Test
    @DisplayName("İşlem zamanı TIMESTAMPTZ olmalı")
    void shouldUseTimestampWithTimeZone() {

        String type = jdbcTemplate.queryForObject(
                """
                SELECT data_type
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'audit_logs'
                AND column_name = 'created_at'
                """,
                String.class
        );

        assertThat(type).isEqualTo("timestamp with time zone");
    }

    @Test
    @DisplayName("Geçerli denetim kaydı eklenebilmeli")
    void shouldInsertValidAuditLog() {

        Long id = insertValidLog();

        assertThat(id).isNotNull();
        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("Kimlik değerleri benzersiz üretilmeli")
    void shouldGenerateUniqueIds() {

        Long firstId = insertValidLog();
        Long secondId = insertValidLog();

        assertThat(firstId).isNotEqualTo(secondId);
    }

    @Test
    @DisplayName("FR-82 İşlem yapan kullanıcı kaydedilmeli")
    void shouldStoreActorId() {

        Long id = insertValidLog();

        Long storedActor = jdbcTemplate.queryForObject(
                "SELECT actor_id FROM audit_logs WHERE id = ?",
                Long.class,
                id
        );

        assertThat(storedActor).isEqualTo(actorId);
    }

    @Test
    @DisplayName("FR-82 İşlem zamanı otomatik oluşturulmalı")
    void shouldGenerateCreationTimeAutomatically() {

        Long id = insertValidLog();

        OffsetDateTime createdAt = jdbcTemplate.queryForObject(
                "SELECT created_at FROM audit_logs WHERE id = ?",
                OffsetDateTime.class,
                id
        );

        assertThat(createdAt).isNotNull();
    }

    @Test
    @DisplayName("Sistem işlemlerinde actor_id NULL olabilmeli")
    void shouldAllowSystemActor() {

        Long id = insertLog(
                null,
                "ITEM_CLOSED",
                "ITEM",
                10L,
                null,
                null,
                "Otomatik kapatma işlemi."
        );

        Long storedActor = jdbcTemplate.queryForObject(
                "SELECT actor_id FROM audit_logs WHERE id = ?",
                Long.class,
                id
        );

        assertThat(storedActor).isNull();
    }

    @Test
    @DisplayName("Olmayan kullanıcıya ait işlem reddedilmeli")
    void shouldRejectUnknownActor() {

        assertDatabaseError(
                () -> insertLog(
                        Long.MAX_VALUE,
                        "USER_ACTIVATED",
                        "USER",
                        1L,
                        null,
                        null,
                        null
                ),
                "23503"
        );
    }

    @Test
    @DisplayName("Denetim kaydı olan kullanıcı fiziksel silinememeli")
    void shouldProtectReferencedActor() {

        insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        "DELETE FROM users WHERE id = ?",
                        actorId
                ),
                "23503"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "USER_REGISTERED",
            "USER_ROLE_CHANGED",
            "USER_ACTIVATED",
            "USER_DEACTIVATED",
            "ITEM_CREATED",
            "ITEM_UPDATED",
            "ITEM_REMOVED",
            "ITEM_CLOSED",
            "ITEM_RECEIVED",
            "ITEM_STATUS_CHANGED",
            "CLAIM_CREATED",
            "CLAIM_APPROVED",
            "CLAIM_REJECTED",
            "CLAIM_CANCELLED",
            "CLAIM_COMPLETED",
            "DELIVERY_COMPLETED"
    })
    @DisplayName("Tanımlı işlem türleri kabul edilmeli")
    void shouldAcceptSupportedActions(String action) {

        String entityType = action.substring(
                0,
                action.indexOf('_')
        );

        Long id = insertLog(
                actorId,
                action,
                entityType,
                10L,
                null,
                null,
                null
        );

        String storedAction = jdbcTemplate.queryForObject(
                "SELECT action FROM audit_logs WHERE id = ?",
                String.class,
                id
        );

        assertThat(storedAction).isEqualTo(action);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "INVALID_ACTION",
            "user_registered",
            "UNKNOWN",
            "USER_ROLE_CHANGED "
    })
    @DisplayName("Tanımsız işlem türleri reddedilmeli")
    void shouldRejectUnknownActions(String action) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        action,
                        "USER",
                        10L,
                        null,
                        null,
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("İşlem türü NULL olamamalı")
    void shouldRejectNullAction() {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        null,
                        "USER",
                        10L,
                        null,
                        null,
                        null
                ),
                "23502"
        );
    }

    @Test
    @DisplayName("Kayıt türü NULL olamamalı")
    void shouldRejectNullEntityType() {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_REGISTERED",
                        null,
                        10L,
                        null,
                        null,
                        null
                ),
                "23502"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "user",
            "1USER",
            "USER NAME",
            "USER-NAME",
            "_USER"
    })
    @DisplayName("Geçersiz kayıt türleri reddedilmeli")
    void shouldRejectInvalidEntityTypes(String entityType) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_REGISTERED",
                        entityType,
                        10L,
                        null,
                        null,
                        null
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 49, 50})
    @DisplayName("Kayıt türü uzunluk sınırları kabul edilmeli")
    void shouldAcceptEntityTypeBoundaries(int length) {

        Long id = insertLog(
                actorId,
                "USER_REGISTERED",
                "A".repeat(length),
                10L,
                null,
                null,
                null
        );

        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("51 karakterlik kayıt türü reddedilmeli")
    void shouldRejectTooLongEntityType() {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_REGISTERED",
                        "A".repeat(51),
                        10L,
                        null,
                        null,
                        null
                ),
                "22001"
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Pozitif olmayan kayıt kimlikleri reddedilmeli")
    void shouldRejectInvalidEntityIds(Long entityId) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_REGISTERED",
                        "USER",
                        entityId,
                        null,
                        null,
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Kayıt kimliği NULL olamamalı")
    void shouldRejectNullEntityId() {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_REGISTERED",
                        "USER",
                        null,
                        null,
                        null,
                        null
                ),
                "23502"
        );
    }

    @Test
    @DisplayName("FR-78 Eski ve yeni roller kaydedilmeli")
    void shouldStoreRoleChanges() {

        Long id = insertValidLog();

        String oldRole = jdbcTemplate.queryForObject(
                """
                SELECT old_value ->> 'role'
                FROM audit_logs
                WHERE id = ?
                """,
                String.class,
                id
        );

        String newRole = jdbcTemplate.queryForObject(
                """
                SELECT new_value ->> 'role'
                FROM audit_logs
                WHERE id = ?
                """,
                String.class,
                id
        );

        assertThat(oldRole).isEqualTo("STUDENT");
        assertThat(newRole).isEqualTo("STAFF");
    }

    @Test
    @DisplayName("FR-79 Hesap durumu değişikliği kaydedilmeli")
    void shouldStoreAccountStatusChanges() {

        Long id = insertLog(
                actorId,
                "USER_DEACTIVATED",
                "USER",
                10L,
                "{\"active\":true}",
                "{\"active\":false}",
                "Hesap pasifleştirildi."
        );

        String value = jdbcTemplate.queryForObject(
                """
                SELECT new_value ->> 'active'
                FROM audit_logs
                WHERE id = ?
                """,
                String.class,
                id
        );

        assertThat(value).isEqualTo("false");
    }

    @Test
    @DisplayName("Eski ve yeni değerler NULL olabilmeli")
    void shouldAllowNullJsonValues() {

        Long id = insertLog(
                actorId,
                "USER_REGISTERED",
                "USER",
                10L,
                null,
                null,
                null
        );

        assertThat(id).isPositive();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "[1,2]",
            "123",
            "true",
            "false",
            "null",
            "\"text\""
    })
    @DisplayName("JSON nesnesi olmayan eski değer reddedilmeli")
    void shouldRejectNonObjectOldValues(String value) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_ROLE_CHANGED",
                        "USER",
                        10L,
                        value,
                        null,
                        null
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]",
            "[1,2]",
            "123",
            "true",
            "false",
            "null",
            "\"text\""
    })
    @DisplayName("JSON nesnesi olmayan yeni değer reddedilmeli")
    void shouldRejectNonObjectNewValues(String value) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_ROLE_CHANGED",
                        "USER",
                        10L,
                        null,
                        value,
                        null
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "invalid-json",
            "{\"role\":}"
    })
    @DisplayName("Bozuk JSON verisi reddedilmeli")
    void shouldRejectMalformedJson(String value) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "USER_ROLE_CHANGED",
                        "USER",
                        10L,
                        value,
                        null,
                        null
                ),
                "22P02"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 499, 500})
    @DisplayName("Geçerli açıklama uzunlukları kabul edilmeli")
    void shouldAcceptDescriptionBoundaries(int length) {

        Long id = insertLog(
                actorId,
                "ITEM_REMOVED",
                "ITEM",
                10L,
                null,
                null,
                "A".repeat(length)
        );

        Integer storedLength = jdbcTemplate.queryForObject(
                """
                SELECT char_length(description)
                FROM audit_logs
                WHERE id = ?
                """,
                Integer.class,
                id
        );

        assertThat(storedLength).isEqualTo(length);
    }

    @Test
    @DisplayName("501 karakterlik açıklama reddedilmeli")
    void shouldRejectTooLongDescription() {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "ITEM_REMOVED",
                        "ITEM",
                        10L,
                        null,
                        null,
                        "A".repeat(501)
                ),
                "22001"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t", "\n"})
    @DisplayName("Boş açıklamalar reddedilmeli")
    void shouldRejectBlankDescriptions(String description) {

        assertDatabaseError(
                () -> insertLog(
                        actorId,
                        "ITEM_REMOVED",
                        "ITEM",
                        10L,
                        null,
                        null,
                        description
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "idx_audit_logs_actor_id",
            "idx_audit_logs_created_at",
            "idx_audit_logs_entity"
    })
    @DisplayName("Denetim indeksleri oluşturulmalı")
    void shouldCreateRequiredIndexes(String indexName) {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                    AND tablename = 'audit_logs'
                    AND indexname = ?
                )
                """,
                Boolean.class,
                indexName
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("FR-84 Denetim kayıtları değiştirilememeli")
    void shouldPreventAuditLogUpdates() {

        Long id = insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        """
                        UPDATE audit_logs
                        SET description = ?
                        WHERE id = ?
                        """,
                        "Değiştirilmiş kayıt",
                        id
                ),
                "P0001"
        );
    }

    @Test
    @DisplayName("FR-84 Denetim kayıtları silinememeli")
    void shouldPreventAuditLogDeletion() {

        Long id = insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        "DELETE FROM audit_logs WHERE id = ?",
                        id
                ),
                "P0001"
        );
    }

    @Test
    @DisplayName("FR-84 Toplu silme engellenmeli")
    void shouldPreventBulkDeletion() {

        insertValidLog();
        insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        "DELETE FROM audit_logs"
                ),
                "P0001"
        );
    }

    @Test
    @DisplayName("FR-84 Toplu güncelleme engellenmeli")
    void shouldPreventBulkUpdate() {

        insertValidLog();
        insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.update(
                        """
                        UPDATE audit_logs
                        SET description = 'Modified'
                        """
                ),
                "P0001"
        );
    }

    @Test
    @DisplayName("FR-84 TRUNCATE işlemi engellenmeli")
    void shouldPreventTruncate() {

        insertValidLog();

        assertDatabaseError(
                () -> jdbcTemplate.execute(
                        "TRUNCATE TABLE audit_logs"
                ),
                "P0001"
        );
    }

    @Test
    @DisplayName("Rollback denetim kaydını geri almalı")
    void shouldRollbackAuditLog() {

        Long id = insertValidLog();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE id = ?
                """,
                Integer.class,
                id
        );

        assertThat(count).isZero();
    }
}