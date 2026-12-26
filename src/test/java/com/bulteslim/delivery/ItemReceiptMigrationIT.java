package com.bulteslim.delivery;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.item.ItemStatus;
import com.bulteslim.user.Role;

@Transactional
@DisplayName("Teslim alma veritabanı ve trigger testleri")
class ItemReceiptMigrationIT extends ItemReceiptFixture {

    private void markReceived() {

        jdbc.update(
                """
                UPDATE items
                SET status = 'RECEIVED'
                WHERE id = ?
                """,
                found.getId()
        );
    }

    private Long insertReceipt(
            Long itemId,
            Long staffId,
            String notes
    ) {

        return jdbc.queryForObject(
                """
                INSERT INTO item_receipts
                (item_id, received_by, notes)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                itemId,
                staffId,
                notes
        );
    }

    private void assertDatabaseError(
            Runnable operation,
            String expectedState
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
                .isEqualTo(expectedState);
    }

    @Test
    @DisplayName("Teslim alma tablosu oluşturulmalı")
    void shouldCreateReceiptTable() {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'item_receipts'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "id",
        "item_id",
        "received_by",
        "received_at",
        "notes",
        "created_at"
    })
    @DisplayName("Teslim alma tablosunun alanları mevcut olmalı")
    void shouldContainRequiredColumns(String column) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                    AND table_name = 'item_receipts'
                    AND column_name = ?
                )
                """,
                Boolean.class,
                column
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Geçerli teslim alma kaydı oluşturulmalı")
    void shouldInsertValidReceipt() {

        markReceived();

        Long id = insertReceipt(
                found.getId(),
                staff.getId(),
                "Eşya teslim alındı."
        );

        assertThat(id).isPositive();

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("FR-66 Teslim alma zamanı otomatik oluşturulmalı")
    void shouldGenerateReceivedAt() {

        markReceived();

        Long id = insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        ItemReceipt receipt = receiptRepository
                .findById(id)
                .orElseThrow();

        assertThat(receipt.getReceivedAt()).isNotNull();

        assertThat(receipt.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Not alanı null olabilmeli")
    void shouldAllowNullNotes() {

        markReceived();

        Long id = insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        ItemReceipt receipt = receiptRepository
                .findById(id)
                .orElseThrow();

        assertThat(receipt.getNotes()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli not uzunlukları kabul edilmeli")
    void shouldAcceptValidNotes(int length) {

        markReceived();

        String notes = "A".repeat(length);

        Long id = insertReceipt(
                found.getId(),
                staff.getId(),
                notes
        );

        assertThat(
                receiptRepository.findById(id)
                        .orElseThrow()
                        .getNotes()
        ).isEqualTo(notes);
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("500 karakteri aşan notlar veritabanında reddedilmeli")
    void shouldRejectOversizedNotes(int length) {

        markReceived();

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        staff.getId(),
                        "A".repeat(length)
                ),
                "22001"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t", "\n"})
    @DisplayName("Yalnızca boşluk içeren notlar reddedilmeli")
    void shouldRejectBlankDatabaseNotes(String notes) {

        markReceived();

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        staff.getId(),
                        notes
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("BR-52 Mükerrer teslim alma kaydı engellenmeli")
    void shouldRejectDuplicateReceipt() {

        markReceived();

        insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        staff.getId(),
                        null
                ),
                "23505"
        );
    }

    @Test
    @DisplayName("Farklı görevli ikinci teslim alma kaydı oluşturamamalı")
    void shouldRejectDuplicateReceiptByDifferentStaff() {

        markReceived();

        insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        otherStaff.getId(),
                        null
                ),
                "23505"
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("BR-48 Trigger görevli olmayan kullanıcıyı reddetmeli")
    void shouldRejectNonStaffRole(Role role) {

        markReceived();

        Long actorId = role == Role.ADMIN
                ? admin.getId()
                : student.getId();

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        actorId,
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Trigger pasif görevliyi reddetmeli")
    void shouldRejectInactiveStaff() {

        markReceived();

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        staff.getId(),
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Trigger olmayan görevliyi reddetmeli")
    void shouldRejectMissingStaff() {

        markReceived();

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        Long.MAX_VALUE,
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Trigger olmayan ilanı reddetmeli")
    void shouldRejectMissingItem() {

        assertDatabaseError(
                () -> insertReceipt(
                        Long.MAX_VALUE,
                        staff.getId(),
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("BR-49 Kayıp eşya için teslim kaydı oluşturulamamalı")
    void shouldRejectLostItem() {

        assertDatabaseError(
                () -> insertReceipt(
                        lost.getId(),
                        staff.getId(),
                        null
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                "ACTIVE",
                "RESERVED",
                "DELIVERED"
            }
    )
    @DisplayName("RECEIVED dışındaki durumlarda kayıt reddedilmeli")
    void shouldRejectInvalidReceiptStatus(ItemStatus status) {

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                status.name(),
                found.getId()
        );

        assertDatabaseError(
                () -> insertReceipt(
                        found.getId(),
                        staff.getId(),
                        null
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Teslim alma kaydı bulunan ilan silinememeli")
    void shouldProtectReferencedItem() {

        markReceived();

        insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        assertDatabaseError(
                () -> jdbc.update(
                        "DELETE FROM items WHERE id = ?",
                        found.getId()
                ),
                "23503"
        );
    }

    @Test
    @DisplayName("Teslim alan görevli fiziksel olarak silinememeli")
    void shouldProtectReferencedStaff() {

        markReceived();

        insertReceipt(
                found.getId(),
                staff.getId(),
                null
        );

        assertDatabaseError(
                () -> jdbc.update(
                        "DELETE FROM users WHERE id = ?",
                        staff.getId()
                ),
                "23503"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "idx_item_receipts_received_by",
        "idx_item_receipts_received_at"
    })
    @DisplayName("Teslim alma indeksleri oluşturulmalı")
    void shouldCreateIndexes(String indexName) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                    AND tablename = 'item_receipts'
                    AND indexname = ?
                )
                """,
                Boolean.class,
                indexName
        );

        assertThat(exists).isTrue();
    }
}