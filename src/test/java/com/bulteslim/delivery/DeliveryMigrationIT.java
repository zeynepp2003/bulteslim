package com.bulteslim.delivery;

import java.sql.SQLException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Fiziksel teslim veritabanı bütünlüğü testleri")
class DeliveryMigrationIT extends DeliveryFixture {

    private Long insert(
            Long itemId,
            Long claimId,
            Long recipientId,
            Long staffId,
            String notes
    ) {

        return jdbc.queryForObject(
                """
                INSERT INTO deliveries (
                    item_id,
                    claim_id,
                    recipient_id,
                    delivered_by,
                    notes
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                itemId,
                claimId,
                recipientId,
                staffId,
                notes
        );
    }

    private Long insertValid(String notes) {

        return insert(
                found.getId(),
                approvedClaim.getId(),
                recipient.getId(),
                staff.getId(),
                notes
        );
    }

    private void assertSqlState(
            String expected,
            Runnable operation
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
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("Deliveries tablosu oluşturulmalı")
    void shouldCreateTable() {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'deliveries'
                    AND table_type = 'BASE TABLE'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    static Stream<Arguments> columnDefinitions() {

        return Stream.of(
                Arguments.of("id", "bigint", "NO"),
                Arguments.of("item_id", "bigint", "NO"),
                Arguments.of("claim_id", "bigint", "NO"),
                Arguments.of("recipient_id", "bigint", "NO"),
                Arguments.of("delivered_by", "bigint", "NO"),
                Arguments.of(
                        "delivered_at",
                        "timestamp with time zone",
                        "NO"
                ),
                Arguments.of(
                        "notes",
                        "character varying",
                        "YES"
                ),
                Arguments.of(
                        "created_at",
                        "timestamp with time zone",
                        "NO"
                )
        );
    }

    @ParameterizedTest
    @MethodSource("columnDefinitions")
    @DisplayName("Teslim tablosu alan tanımları doğru olmalı")
    void shouldHaveExpectedColumn(
            String column,
            String type,
            String nullable
    ) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                    AND table_name = 'deliveries'
                    AND column_name = ?
                    AND data_type = ?
                    AND is_nullable = ?
                )
                """,
                Boolean.class,
                column,
                type,
                nullable
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Not alanı en fazla 500 karakter olmalı")
    void shouldHaveCorrectNotesLength() {

        Integer length = jdbc.queryForObject(
                """
                SELECT character_maximum_length
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'deliveries'
                AND column_name = 'notes'
                """,
                Integer.class
        );

        assertThat(length).isEqualTo(500);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "pk_deliveries",
        "uk_deliveries_item",
        "uk_deliveries_claim",
        "fk_deliveries_item",
        "fk_deliveries_claim",
        "fk_deliveries_recipient",
        "fk_deliveries_staff",
        "fk_deliveries_receipt",
        "ck_deliveries_notes",
        "ck_deliveries_distinct_users"
    })
    @DisplayName("Veritabanı kısıtlamaları tanımlanmalı")
    void shouldCreateConstraint(String constraint) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_constraint
                    WHERE conrelid = 'public.deliveries'::regclass
                    AND conname = ?
                    AND convalidated
                )
                """,
                Boolean.class,
                constraint
        );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "idx_deliveries_recipient_id",
        "idx_deliveries_delivered_by",
        "idx_deliveries_delivered_at",
        "idx_deliveries_recipient_history"
    })
    @DisplayName("Teslim indeksleri oluşturulmalı")
    void shouldCreateIndex(String index) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                    AND tablename = 'deliveries'
                    AND indexname = ?
                )
                """,
                Boolean.class,
                index
        );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "trg_validate_delivery",
        "trg_prevent_delivery_update"
    })
    @DisplayName("Teslim trigger mekanizmaları etkin olmalı")
    void shouldCreateTrigger(String trigger) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_trigger
                    WHERE tgrelid = 'public.deliveries'::regclass
                    AND tgname = ?
                    AND tgenabled IN ('O', 'A')
                    AND NOT tgisinternal
                )
                """,
                Boolean.class,
                trigger
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Geçerli teslim kaydı oluşturulabilmeli")
    void shouldInsertValidDelivery() {

        Long id = insertValid(NOTES);

        assertThat(id).isPositive();

        assertThat(deliveryCount()).isEqualTo(1L);

        String savedNotes = jdbc.queryForObject(
                "SELECT notes FROM deliveries WHERE id = ?",
                String.class,
                id
        );

        assertThat(savedNotes).isEqualTo(NOTES);
    }

    @Test
    @DisplayName("Teslim tarihleri otomatik oluşturulmalı")
    void shouldGenerateTimestamps() {

        Long id = insertValid(NOTES);

        Boolean valid = jdbc.queryForObject(
                """
                SELECT delivered_at IS NOT NULL
                    AND created_at IS NOT NULL
                    AND delivered_at = CURRENT_TIMESTAMP
                    AND created_at = CURRENT_TIMESTAMP
                FROM deliveries
                WHERE id = ?
                """,
                Boolean.class,
                id
        );

        assertThat(valid).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "A",
        "Teslim edildi.",
        "Kimlik doğrulandı.",
        "Birinci satır\nİkinci satır",
        "ÇĞİÖŞÜ çğıöşü"
    })
    @DisplayName("Geçerli teslim notları kabul edilmeli")
    void shouldAcceptValidNotes(String notes) {

        Long id = insertValid(notes);

        String saved = jdbc.queryForObject(
                "SELECT notes FROM deliveries WHERE id = ?",
                String.class,
                id
        );

        assertThat(saved).isEqualTo(notes);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli not uzunlukları kabul edilmeli")
    void shouldAcceptNotesLength(int length) {

        String notes = "A".repeat(length);

        Long id = insertValid(notes);

        Integer actual = jdbc.queryForObject(
                """
                SELECT char_length(notes)
                FROM deliveries
                WHERE id = ?
                """,
                Integer.class,
                id
        );

        assertThat(actual).isEqualTo(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("500 karakteri aşan notlar reddedilmeli")
    void shouldRejectLongNotes(int length) {

        assertSqlState(
                "22001",
                () -> insertValid("A".repeat(length))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        " ",
        "     ",
        "\t",
        "\n",
        "\r",
        " \t\n ",
        " Açıklama",
        "Açıklama ",
        " Açıklama ",
        "\tAçıklama",
        "Açıklama\n"
    })
    @DisplayName("Geçersiz teslim notları reddedilmeli")
    void shouldRejectInvalidNotes(String notes) {

        assertSqlState(
                "23514",
                () -> insertValid(notes)
        );
    }

    @Test
    @DisplayName("Aynı teslim işlemi tekrarlanamamalı")
    void shouldRejectDuplicateDelivery() {

        insertValid(NOTES);

        assertSqlState(
                "23505",
                () -> insertValid(NOTES)
        );
    }

    @Test
    @DisplayName("Başka görevli aynı eşyayı tekrar teslim edememeli")
    void shouldRejectDuplicateWithAnotherStaff() {

        insertValid(NOTES);

        assertSqlState(
                "23505",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        otherStaff.getId(),
                        NOTES
                )
        );
    }

    @Test
    @DisplayName("Öğrenci teslim işlemi gerçekleştirememeli")
    void shouldRejectStudentAsStaff() {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        student.getId(),
                        NOTES
                )
        );
    }

    @Test
    @DisplayName("Yönetici görevli yerine teslim yapamamalı")
    void shouldRejectAdminAsStaff() {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        admin.getId(),
                        NOTES
                )
        );
    }

    @Test
    @DisplayName("Pasif görevli teslim yapamamalı")
    void shouldRejectInactiveStaff() {

        jdbc.update(
                """
                UPDATE users
                SET is_active = FALSE
                WHERE id = ?
                """,
                staff.getId()
        );

        assertSqlState(
                "23514",
                () -> insertValid(NOTES)
        );
    }

    @Test
    @DisplayName("Pasif öğrenciye teslim yapılamamalı")
    void shouldRejectInactiveRecipient() {

        jdbc.update(
                """
                UPDATE users
                SET is_active = FALSE
                WHERE id = ?
                """,
                recipient.getId()
        );

        assertSqlState(
                "23514",
                () -> insertValid(NOTES)
        );
    }

    @Test
    @DisplayName("Öğrenci rolünü kaybeden kişiye teslim yapılamamalı")
    void shouldRejectRecipientWithChangedRole() {

        jdbc.update(
                """
                UPDATE users
                SET role = 'STAFF'
                WHERE id = ?
                """,
                recipient.getId()
        );

        assertSqlState(
                "23514",
                () -> insertValid(NOTES)
        );
    }

    @Test
    @DisplayName("Talep sahibi dışında birine teslim yapılamamalı")
    void shouldRejectWrongRecipient() {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        student.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    @Test
    @DisplayName("Teslim eden ve alan aynı kişi olamamalı")
    void shouldRejectSameUser() {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        staff.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    @Test
    @DisplayName("Kayıp ilanı üzerinden teslim yapılamamalı")
    void shouldRejectLostItem() {

        assertSqlState(
                "23514",
                () -> insert(
                        lost.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "ACTIVE",
        "RECEIVED",
        "DELIVERED"
    })
    @DisplayName("Rezerve edilmemiş eşya teslim edilememeli")
    void shouldRejectInvalidItemStatus(String status) {

        jdbc.update(
                """
                UPDATE items
                SET status = ?
                WHERE id = ?
                """,
                status,
                found.getId()
        );

        assertSqlState(
                "23514",
                () -> insertValid(NOTES)
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(Long id) {

        assertSqlState(
                "23514",
                () -> insert(
                        id,
                        approvedClaim.getId(),
                        recipient.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Geçersiz talep kimliği reddedilmeli")
    void shouldRejectInvalidClaimId(Long id) {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        id,
                        recipient.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Geçersiz görevli kimliği reddedilmeli")
    void shouldRejectInvalidStaffId(Long id) {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        id,
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Geçersiz alıcı kimliği reddedilmeli")
    void shouldRejectInvalidRecipientId(Long id) {

        assertSqlState(
                "23514",
                () -> insert(
                        found.getId(),
                        approvedClaim.getId(),
                        id,
                        staff.getId(),
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "item_id",
        "claim_id",
        "recipient_id",
        "delivered_by"
    })
    @DisplayName("Zorunlu ilişkiler boş bırakılamamalı")
    void shouldRejectNullRelationship(String field) {

        Long itemId = "item_id".equals(field)
                ? null : found.getId();

        Long claimId = "claim_id".equals(field)
                ? null : approvedClaim.getId();

        Long recipientId = "recipient_id".equals(field)
                ? null : recipient.getId();

        Long staffId = "delivered_by".equals(field)
                ? null : staff.getId();

        assertSqlState(
                "23514",
                () -> insert(
                        itemId,
                        claimId,
                        recipientId,
                        staffId,
                        NOTES
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "notes",
        "item_id",
        "claim_id",
        "recipient_id",
        "delivered_by",
        "delivered_at",
        "created_at",
        "id"
    })
    @DisplayName("Teslim kayıtları güncellenememeli")
    void shouldPreventUpdates(String column) {

        Long id = insertValid(NOTES);

        String sql = "UPDATE deliveries SET "
                + column + " = " + column
                + " WHERE id = ?";

        assertSqlState(
                "23514",
                () -> jdbc.update(sql, id)
        );
    }

    @Test
    @DisplayName("Teslim notunun değiştirilmesi engellenmeli")
    void shouldPreventNotesModification() {

        Long id = insertValid(NOTES);

        assertSqlState(
                "23514",
                () -> jdbc.update(
                        """
                        UPDATE deliveries
                        SET notes = ?
                        WHERE id = ?
                        """,
                        "Değiştirilmiş teslim açıklaması",
                        id
                )
        );
    }

    @Test
    @DisplayName("Teslim edilmiş eşyanın kabul kaydı silinememeli")
    void shouldProtectReceiptReference() {

        insertValid(NOTES);

        assertSqlState(
                "23503",
                () -> jdbc.update(
                        """
                        DELETE FROM item_receipts
                        WHERE item_id = ?
                        """,
                        found.getId()
                )
        );
    }
}