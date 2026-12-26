package com.bulteslim.claim;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.item.Item;
import com.bulteslim.item.ItemType;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

@Transactional
@DisplayName("Teslim talebi migration entegrasyon testleri")
class ClaimMigrationIT extends ClaimFixture {

    @Test
    @DisplayName("Claims tablosu oluşturulmalı")
    void shouldCreateClaimsTable() {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                        AND table_name = 'claims'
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
            "claimant_id",
            "ownership_description",
            "status",
            "rejection_reason",
            "reviewed_by",
            "reviewed_at",
            "cancelled_at",
            "created_at",
            "updated_at",
            "version"
    })
    @DisplayName("Gerekli kolonlar bulunmalı")
    void shouldContainRequiredColumns(String column) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                        AND table_name = 'claims'
                        AND column_name = ?
                )
                """,
                Boolean.class,
                column
        );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "uk_claims_active_student_item",
            "uk_claims_approved_item",
            "idx_claims_item_id",
            "idx_claims_claimant_id",
            "idx_claims_reviewed_by",
            "idx_claims_status",
            "idx_claims_created"
    })
    @DisplayName("Teslim talebi indeksleri oluşturulmalı")
    void shouldCreateIndexes(String index) {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_indexes
                    WHERE schemaname = 'public'
                        AND tablename = 'claims'
                        AND indexname = ?
                )
                """,
                Boolean.class,
                index
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Yeni talep PENDING olmalı")
    void shouldDefaultToPending() {

        Long id = insertValidClaim();

        assertThat(id).isPositive();

        assertThat(databaseStatus(id))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Başlangıç sürümü sıfır olmalı")
    void shouldDefaultVersionToZero() {

        Long id = insertValidClaim();

        Long version = jdbc.queryForObject(
                "SELECT version FROM claims WHERE id = ?",
                Long.class,
                id
        );

        assertThat(version).isZero();
    }

    @Test
    @DisplayName("Tarih alanları otomatik oluşturulmalı")
    void shouldGenerateTimestamps() {

        Long id = insertValidClaim();

        Boolean valid = jdbc.queryForObject(
                """
                SELECT created_at IS NOT NULL
                    AND updated_at IS NOT NULL
                FROM claims
                WHERE id = ?
                """,
                Boolean.class,
                id
        );

        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Başlangıç değerlendirme alanları boş olmalı")
    void shouldHaveEmptyReviewInformation() {

        Long id = insertValidClaim();

        Boolean valid = jdbc.queryForObject(
                """
                SELECT reviewed_by IS NULL
                    AND reviewed_at IS NULL
                    AND rejection_reason IS NULL
                    AND cancelled_at IS NULL
                FROM claims
                WHERE id = ?
                """,
                Boolean.class,
                id
        );

        assertThat(valid).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 500, 999, 1000})
    @DisplayName("Geçerli sahiplik açıklamaları kabul edilmeli")
    void shouldAcceptValidDescriptionLength(int length) {

        Long id = insertClaim(
                found.getId(),
                claimant.getId(),
                "a".repeat(length)
        );

        assertThat(id).isPositive();

        Integer savedLength = jdbc.queryForObject(
                """
                SELECT char_length(ownership_description)
                FROM claims
                WHERE id = ?
                """,
                Integer.class,
                id
        );

        assertThat(savedLength).isEqualTo(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 18, 19, 1001, 1002})
    @DisplayName("Geçersiz açıklama uzunlukları reddedilmeli")
    void shouldRejectInvalidDescriptionLength(int length) {

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        claimant.getId(),
                        "a".repeat(length)
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("NULL sahiplik açıklaması reddedilmeli")
    void shouldRejectNullDescription() {

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        claimant.getId(),
                        null
                ),
                "23502"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "                    ",
            " Sahiplik açıklaması yeterince uzun",
            "Sahiplik açıklaması yeterince uzun ",
            "\tSahiplik açıklaması yeterince uzun",
            "Sahiplik açıklaması yeterince uzun\n"
    })
    @DisplayName("Geçersiz boşluk içeren açıklamalar reddedilmeli")
    void shouldRejectInvalidWhitespace(String description) {

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        claimant.getId(),
                        description
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Öğrenci kendi ilanına talep gönderememeli")
    void shouldRejectOwnItem() {

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        student.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Kayıp ilanına talep gönderilememeli")
    void shouldRejectLostItem() {

        assertDatabaseError(
                () -> insertClaim(
                        lost.getId(),
                        claimant.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Teslim alınmamış ilan reddedilmeli")
    void shouldRejectActiveFoundItem() {

        Item activeItem = createItem(ItemType.FOUND);

        assertDatabaseError(
                () -> insertClaim(
                        activeItem.getId(),
                        claimant.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "RESERVED",
            "DELIVERED"
    })
    @DisplayName("Talebe kapalı ilanlar reddedilmeli")
    void shouldRejectUnavailableItem(String status) {

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                status,
                found.getId()
        );

        assertDatabaseError(
                this::insertValidClaim,
                "23514"
        );
    }

    @Test
    @DisplayName("Kaldırılmış ilana talep gönderilememeli")
    void shouldRejectRemovedItem() {

        jdbc.update(
                """
                UPDATE items
                SET status = 'REMOVED',
                    removed_by = ?,
                    removed_at = CURRENT_TIMESTAMP,
                    removal_reason = ?
                WHERE id = ?
                """,
                staff.getId(),
                REJECTION_REASON,
                found.getId()
        );

        assertDatabaseError(
                this::insertValidClaim,
                "23514"
        );
    }

    @Test
    @DisplayName("Mevcut olmayan ilan reddedilmeli")
    void shouldRejectMissingItem() {

        assertDatabaseError(
                () -> insertClaim(
                        Long.MAX_VALUE,
                        claimant.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Mevcut olmayan öğrenci reddedilmeli")
    void shouldRejectMissingClaimant() {

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        Long.MAX_VALUE,
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci dışındaki roller talep oluşturamamalı")
    void shouldRejectNonStudent(Role role) {

        AppUser user = createUser(role);

        assertDatabaseError(
                () -> insertClaim(
                        found.getId(),
                        user.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Pasif öğrenci talep oluşturamamalı")
    void shouldRejectInactiveStudent() {

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertDatabaseError(
                this::insertValidClaim,
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "APPROVED",
            "REJECTED",
            "CANCELLED",
            "COMPLETED",
            "INVALID",
            "pending"
    })
    @DisplayName("Başlangıç durumu yalnızca PENDING olmalı")
    void shouldRejectInvalidInitialStatus(String status) {

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        INSERT INTO claims(
                            item_id,
                            claimant_id,
                            ownership_description,
                            status
                        )
                        VALUES (?, ?, ?, ?)
                        """,
                        found.getId(),
                        claimant.getId(),
                        DESCRIPTION,
                        status
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Negatif sürüm reddedilmeli")
    void shouldRejectNegativeVersion() {

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        INSERT INTO claims(
                            item_id,
                            claimant_id,
                            ownership_description,
                            version
                        )
                        VALUES (?, ?, ?, -1)
                        """,
                        found.getId(),
                        claimant.getId(),
                        DESCRIPTION
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Mükerrer aktif talep engellenmeli")
    void shouldRejectDuplicatePendingClaim() {

        insertValidClaim();

        assertDatabaseError(
                this::insertValidClaim,
                "23505"
        );
    }

    @Test
    @DisplayName("Onaylanmış talep varken tekrar talep engellenmeli")
    void shouldRejectDuplicateApprovedClaim() {

        Long id = insertValidClaim();

        approveClaim(id);

        assertDatabaseError(
                this::insertValidClaim,
                "23505"
        );
    }

    @Test
    @DisplayName("Farklı öğrenciler aynı ilana talep gönderebilmeli")
    void shouldAllowDifferentStudents() {

        Long first = insertValidClaim();

        Long second = insertClaim(
                found.getId(),
                secondClaimant.getId(),
                DESCRIPTION
        );

        assertThat(first).isNotEqualTo(second);

        assertThat(databaseStatus(first))
                .isEqualTo("PENDING");

        assertThat(databaseStatus(second))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Ret sonrasında yeniden talep oluşturulabilmeli")
    void shouldAllowNewClaimAfterRejection() {

        Long previous = insertValidClaim();

        rejectClaim(previous, REJECTION_REASON);

        Long next = insertValidClaim();

        assertThat(next).isNotEqualTo(previous);

        assertThat(databaseStatus(previous))
                .isEqualTo("REJECTED");

        assertThat(databaseStatus(next))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("İptal sonrasında yeniden talep oluşturulabilmeli")
    void shouldAllowNewClaimAfterCancellation() {

        Long previous = insertValidClaim();

        cancelClaim(previous);

        Long next = insertValidClaim();

        assertThat(next).isNotEqualTo(previous);

        assertThat(databaseStatus(previous))
                .isEqualTo("CANCELLED");

        assertThat(databaseStatus(next))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Aynı eşya için iki talep onaylanamamalı")
    void shouldPreventMultipleApprovals() {

        Long first = insertValidClaim();

        Long second = insertClaim(
                found.getId(),
                secondClaimant.getId(),
                DESCRIPTION
        );

        approveClaim(first);

        assertDatabaseError(
                () -> approveClaim(second),
                "23505"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 250, 499, 500})
    @DisplayName("Geçerli ret gerekçeleri kabul edilmeli")
    void shouldAcceptValidRejectionReason(int length) {

        Long id = insertValidClaim();

        rejectClaim(id, "a".repeat(length));

        assertThat(databaseStatus(id))
                .isEqualTo("REJECTED");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 8, 9})
    @DisplayName("Kısa ret gerekçeleri reddedilmeli")
    void shouldRejectShortReason(int length) {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> rejectClaim(id, "a".repeat(length)),
                "23514"
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "          ",
            " Geçersiz gerekçe",
            "Geçersiz gerekçe "
    })
    @DisplayName("Boş veya geçersiz ret gerekçesi reddedilmeli")
    void shouldRejectInvalidReason(String reason) {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> rejectClaim(id, reason),
                "23514"
        );
    }

    @Test
    @DisplayName("500 karakterden uzun ret gerekçesi reddedilmeli")
    void shouldRejectOversizedReason() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> rejectClaim(id, "a".repeat(501)),
                "22001"
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Görevli olmayan kullanıcı değerlendirememeli")
    void shouldRejectUnauthorizedReviewer(Role role) {

        Long id = insertValidClaim();

        AppUser reviewer = createUser(role);

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET status = 'APPROVED',
                            reviewed_by = ?,
                            reviewed_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        reviewer.getId(),
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Pasif görevli değerlendirme yapamamalı")
    void shouldRejectInactiveReviewer() {

        Long id = insertValidClaim();

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertDatabaseError(
                () -> approveClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("Pasif öğrencinin talebi onaylanamamalı")
    void shouldRejectApprovalForInactiveStudent() {

        Long id = insertValidClaim();

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertDatabaseError(
                () -> approveClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("Teslim alma kaydı olmadan onay yapılamamalı")
    void shouldRequireItemReceiptForApproval() {

        Long id = insertValidClaim();

        jdbc.update(
                "DELETE FROM item_receipts WHERE item_id = ?",
                found.getId()
        );

        assertDatabaseError(
                () -> approveClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("Değerlendirme zamanı zorunlu olmalı")
    void shouldRequireReviewTime() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET status = 'APPROVED',
                            reviewed_by = ?
                        WHERE id = ?
                        """,
                        staff.getId(),
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("İptal zamanı zorunlu olmalı")
    void shouldRequireCancellationTime() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET status = 'CANCELLED'
                        WHERE id = ?
                        """,
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Talep sahibi değiştirilememeli")
    void shouldProtectClaimant() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET claimant_id = ?,
                            status = 'CANCELLED',
                            cancelled_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        secondClaimant.getId(),
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Talebin ilanı değiştirilememeli")
    void shouldProtectItemId() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET item_id = ?,
                            status = 'CANCELLED',
                            cancelled_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        lost.getId(),
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Sahiplik açıklaması değiştirilememeli")
    void shouldProtectOwnershipDescription() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET ownership_description = ?,
                            status = 'CANCELLED',
                            cancelled_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        "Sonradan değiştirilmiş sahiplik açıklaması.",
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Oluşturulma zamanı değiştirilememeli")
    void shouldProtectCreationTime() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET created_at = created_at
                                - INTERVAL '1 day',
                            status = 'CANCELLED',
                            cancelled_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Bekleyen talep doğrudan tamamlanamamalı")
    void shouldRejectDirectCompletion() {

        Long id = insertValidClaim();

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET status = 'COMPLETED',
                            reviewed_by = ?,
                            reviewed_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """,
                        staff.getId(),
                        id
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Reddedilen talep yeniden onaylanamamalı")
    void shouldRejectReapprovalAfterRejection() {

        Long id = insertValidClaim();

        rejectClaim(id, REJECTION_REASON);

        assertDatabaseError(
                () -> approveClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("İptal edilen talep yeniden onaylanamamalı")
    void shouldRejectApprovalAfterCancellation() {

        Long id = insertValidClaim();

        cancelClaim(id);

        assertDatabaseError(
                () -> approveClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("Onaylanan talep iptal edilememeli")
    void shouldRejectCancellationAfterApproval() {

        Long id = insertValidClaim();

        approveClaim(id);

        assertDatabaseError(
                () -> cancelClaim(id),
                "23514"
        );
    }

    @Test
    @DisplayName("Tamamlama sırasında görevli değiştirilememeli")
    void shouldProtectReviewInformation() {

        Long id = insertValidClaim();

        approveClaim(id);

        assertDatabaseError(
                () -> jdbc.update(
                        """
                        UPDATE claims
                        SET status = 'COMPLETED',
                            reviewed_by = ?
                        WHERE id = ?
                        """,
                        otherStaff.getId(),
                        id
                ),
                "23514"
        );
    }
}