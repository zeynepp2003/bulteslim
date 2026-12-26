package com.bulteslim.claim;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Teslim talebi repository entegrasyon testleri")
class ClaimRepositoryIT extends ClaimFixture {

    private static final List<ClaimStatus> ACTIVE_STATUSES =
            List.of(
                    ClaimStatus.PENDING,
                    ClaimStatus.APPROVED
            );

    private Claim reload(Long id) {

        manager.clear();

        return claimRepository.findById(id)
                .orElseThrow();
    }

    private PageRequest pageRequest(
            int page,
            int size
    ) {

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        "id"
                )
        );
    }

    private Claim createWithStatus(ClaimStatus status) {

        Claim claim = saveClaim();

        switch (status) {

            case PENDING -> {
                return claim;
            }

            case APPROVED -> claim.approve(staff.getId());

            case REJECTED -> claim.reject(
                    staff.getId(),
                    REJECTION_REASON
            );

            case CANCELLED -> claim.cancel();

            case COMPLETED -> {

                claim.approve(staff.getId());

                claimRepository.saveAndFlush(claim);

                claim.complete();
            }
        }

        return claimRepository.saveAndFlush(claim);
    }

    @Test
    @DisplayName("FR-45 Teslim talebi kaydedilebilmeli")
    void shouldSaveClaim() {

        Claim claim = saveClaim();

        assertThat(claim.getId()).isNotNull();
        assertThat(claim.getId()).isPositive();
    }

    @Test
    @DisplayName("Kaydedilen talep yeniden okunabilmeli")
    void shouldReloadClaim() {

        Claim saved = saveClaim();

        Claim claim = reload(saved.getId());

        assertThat(claim.getId())
                .isEqualTo(saved.getId());

        assertThat(claim.getItemId())
                .isEqualTo(found.getId());

        assertThat(claim.getClaimantId())
                .isEqualTo(claimant.getId());

        assertThat(claim.getOwnershipDescription())
                .isEqualTo(DESCRIPTION);
    }

    @Test
    @DisplayName("FR-50 Yeni talep beklemede olmalı")
    void shouldCreatePendingClaim() {

        Claim claim = reload(saveClaim().getId());

        assertThat(claim.getStatus())
                .isEqualTo(ClaimStatus.PENDING);
    }

    @Test
    @DisplayName("Yeni talebin sürümü sıfır olmalı")
    void shouldStartWithZeroVersion() {

        Claim claim = saveClaim();

        assertThat(claim.getVersion()).isZero();
    }

    @Test
    @DisplayName("Yeni talebin tarihleri oluşturulmalı")
    void shouldGenerateCreationDates() {

        Claim claim = saveClaim();

        assertThat(claim.getCreatedAt()).isNotNull();

        assertThat(claim.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Yeni talebin değerlendirme bilgileri boş olmalı")
    void shouldInitializeEmptyReviewFields() {

        Claim claim = reload(saveClaim().getId());

        assertThat(claim.getReviewedBy()).isNull();
        assertThat(claim.getReviewedAt()).isNull();
        assertThat(claim.getRejectionReason()).isNull();
        assertThat(claim.getCancelledAt()).isNull();
    }

    @Test
    @DisplayName("Sahiplik açıklamasının dış boşlukları temizlenmeli")
    void shouldTrimOwnershipDescription() {

        Claim claim = claimRepository.saveAndFlush(
                new Claim(
                        found.getId(),
                        claimant.getId(),
                        "  " + DESCRIPTION + "  "
                )
        );

        Claim saved = reload(claim.getId());

        assertThat(saved.getOwnershipDescription())
                .isEqualTo(DESCRIPTION);
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 999, 1000})
    @DisplayName("Açıklama uzunluğu kayıtta korunmalı")
    void shouldPreserveDescriptionLength(int length) {

        String description = "ş".repeat(length);

        Claim claim = claimRepository.saveAndFlush(
                new Claim(
                        found.getId(),
                        claimant.getId(),
                        description
                )
        );

        assertThat(
                reload(claim.getId())
                        .getOwnershipDescription()
        ).isEqualTo(description);
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() {

        String description =
                "Öğrenci kimliğim çantanın iç gözündedir. ÜŞĞİÇÖ";

        Claim claim = claimRepository.saveAndFlush(
                new Claim(
                        found.getId(),
                        claimant.getId(),
                        description
                )
        );

        assertThat(
                reload(claim.getId())
                        .getOwnershipDescription()
        ).isEqualTo(description);
    }

    @Test
    @DisplayName("Farklı talepler benzersiz kimlik almalı")
    void shouldGenerateUniqueIds() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        assertThat(first.getId())
                .isNotEqualTo(second.getId());
    }

    @Test
    @DisplayName("Mevcut olmayan talep boş dönmeli")
    void shouldReturnEmptyForMissingClaim() {

        assertThat(
                claimRepository.findById(Long.MAX_VALUE)
        ).isEmpty();
    }

    @Test
    @DisplayName("Talep kimliğinden ilan kimliği bulunabilmeli")
    void shouldFindItemIdByClaimId() {

        Claim claim = saveClaim();

        assertThat(
                claimRepository.findItemIdById(claim.getId())
        ).contains(found.getId());
    }

    @Test
    @DisplayName("Olmayan talep için ilan kimliği dönmemeli")
    void shouldReturnEmptyItemIdForMissingClaim() {

        assertThat(
                claimRepository.findItemIdById(Long.MAX_VALUE)
        ).isEmpty();
    }

    @Test
    @DisplayName("Talep güncelleme kilidiyle okunabilmeli")
    void shouldFindClaimForUpdate() {

        Claim claim = saveClaim();

        manager.clear();

        Claim locked = claimRepository
                .findByIdForUpdate(claim.getId())
                .orElseThrow();

        assertThat(locked.getId())
                .isEqualTo(claim.getId());

        assertThat(manager.getLockMode(locked))
                .isEqualTo(
                        jakarta.persistence.LockModeType
                                .PESSIMISTIC_WRITE
                );
    }

    @Test
    @DisplayName("Olmayan talep kilit sorgusunda boş dönmeli")
    void shouldReturnEmptyForMissingLockedClaim() {

        assertThat(
                claimRepository.findByIdForUpdate(
                        Long.MAX_VALUE
                )
        ).isEmpty();
    }

    @Test
    @DisplayName("FR-55 Talep onaylanabilmeli")
    void shouldApproveClaim() {

        Claim claim = saveClaim();

        claim.approve(staff.getId());

        claimRepository.saveAndFlush(claim);

        Claim approved = reload(claim.getId());

        assertThat(approved.getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(approved.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(approved.getReviewedAt()).isNotNull();
        assertThat(approved.getRejectionReason()).isNull();
        assertThat(approved.getCancelledAt()).isNull();
    }

    @Test
    @DisplayName("FR-56 Talep gerekçeli reddedilebilmeli")
    void shouldRejectClaim() {

        Claim claim = saveClaim();

        claim.reject(
                staff.getId(),
                REJECTION_REASON
        );

        claimRepository.saveAndFlush(claim);

        Claim rejected = reload(claim.getId());

        assertThat(rejected.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(rejected.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(rejected.getReviewedAt()).isNotNull();

        assertThat(rejected.getRejectionReason())
                .isEqualTo(REJECTION_REASON);

        assertThat(rejected.getCancelledAt()).isNull();
    }

    @Test
    @DisplayName("Ret gerekçesinin dış boşlukları temizlenmeli")
    void shouldTrimRejectionReason() {

        Claim claim = saveClaim();

        claim.reject(
                staff.getId(),
                "  " + REJECTION_REASON + "  "
        );

        claimRepository.saveAndFlush(claim);

        assertThat(
                reload(claim.getId()).getRejectionReason()
        ).isEqualTo(REJECTION_REASON);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 499, 500})
    @DisplayName("Ret gerekçesi eksiksiz kaydedilmeli")
    void shouldPreserveRejectionReason(int length) {

        Claim claim = saveClaim();

        String reason = "a".repeat(length);

        claim.reject(staff.getId(), reason);

        claimRepository.saveAndFlush(claim);

        assertThat(
                reload(claim.getId()).getRejectionReason()
        ).isEqualTo(reason);
    }

    @Test
    @DisplayName("FR-52 Bekleyen talep iptal edilebilmeli")
    void shouldCancelClaim() {

        Claim claim = saveClaim();

        claim.cancel();

        claimRepository.saveAndFlush(claim);

        Claim cancelled = reload(claim.getId());

        assertThat(cancelled.getStatus())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(cancelled.getCancelledAt()).isNotNull();
        assertThat(cancelled.getReviewedBy()).isNull();
        assertThat(cancelled.getReviewedAt()).isNull();
        assertThat(cancelled.getRejectionReason()).isNull();
    }

    @Test
    @DisplayName("Onaylanan talebin durumu tamamlanabilmeli")
    void shouldCompleteApprovedClaim() {

        Claim approved = createWithStatus(
                ClaimStatus.APPROVED
        );

        Claim claim = reload(approved.getId());

        Instant reviewedAt = claim.getReviewedAt();

        claim.complete();

        claimRepository.saveAndFlush(claim);

        Claim completed = reload(claim.getId());

        assertThat(completed.getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);

        assertThat(completed.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(completed.getReviewedAt())
                .isEqualTo(reviewedAt);

        assertThat(completed.getRejectionReason()).isNull();
        assertThat(completed.getCancelledAt()).isNull();
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("Tüm talep durumları doğru saklanmalı")
    void shouldPersistEveryClaimStatus(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThat(reload(claim.getId()).getStatus())
                .isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "APPROVED",
                    "REJECTED",
                    "CANCELLED"
            }
    )
    @DisplayName("Durum değişikliğinde sürüm artmalı")
    void shouldIncrementVersion(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThat(reload(claim.getId()).getVersion())
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("İki durum değişikliğinde sürüm iki olmalı")
    void shouldIncrementVersionTwice() {

        Claim claim = createWithStatus(
                ClaimStatus.COMPLETED
        );

        assertThat(reload(claim.getId()).getVersion())
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("Güncellemede oluşturulma zamanı korunmalı")
    void shouldPreserveCreationTime() {

        Claim claim = saveClaim();

        Instant createdAt = claim.getCreatedAt();

        claim.cancel();

        claimRepository.saveAndFlush(claim);

        Claim saved = reload(claim.getId());

        assertThat(saved.getCreatedAt())
                .isEqualTo(createdAt);

        assertThat(saved.getUpdatedAt())
                .isAfterOrEqualTo(createdAt);
    }

    @Test
    @DisplayName("Değişiklik yapılmadan sürüm artmamalı")
    void shouldNotIncrementVersionWithoutChanges() {

        Claim claim = saveClaim();

        long version = claim.getVersion();

        claimRepository.saveAndFlush(claim);

        assertThat(reload(claim.getId()).getVersion())
                .isEqualTo(version);
    }

    @Test
    @DisplayName("Eski sürüm üzerinden güncelleme engellenmeli")
    void shouldRejectStaleVersion() {

        Claim claim = saveClaim();

        int updated = jdbc.update(
                """
                UPDATE claims
                SET status = 'CANCELLED',
                    cancelled_at = CURRENT_TIMESTAMP,
                    version = version + 1
                WHERE id = ?
                """,
                claim.getId()
        );

        assertThat(updated).isEqualTo(1);

        claim.approve(staff.getId());

        assertThatThrownBy(
                () -> claimRepository.saveAndFlush(claim)
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "APPROVED",
                    "REJECTED",
                    "CANCELLED",
                    "COMPLETED"
            }
    )
    @DisplayName("Beklemeyen talep tekrar onaylanamamalı")
    void shouldPreventRepeatedApproval(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThatThrownBy(
                () -> claim.approve(staff.getId())
        ).isInstanceOf(IllegalStateException.class);

        assertThat(claim.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "APPROVED",
                    "REJECTED",
                    "CANCELLED",
                    "COMPLETED"
            }
    )
    @DisplayName("Beklemeyen talep reddedilememeli")
    void shouldPreventRepeatedRejection(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThatThrownBy(
                () -> claim.reject(
                        staff.getId(),
                        REJECTION_REASON
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(claim.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "APPROVED",
                    "REJECTED",
                    "CANCELLED",
                    "COMPLETED"
            }
    )
    @DisplayName("Beklemeyen talep iptal edilememeli")
    void shouldPreventInvalidCancellation(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThatThrownBy(claim::cancel)
                .isInstanceOf(IllegalStateException.class);

        assertThat(claim.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "PENDING",
                    "REJECTED",
                    "CANCELLED",
                    "COMPLETED"
            }
    )
    @DisplayName("Onaylanmamış talep tamamlanamamalı")
    void shouldPreventInvalidCompletion(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        assertThatThrownBy(claim::complete)
                .isInstanceOf(IllegalStateException.class);

        assertThat(claim.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {"PENDING", "APPROVED"}
    )
    @DisplayName("Aktif teslim talepleri tespit edilmeli")
    void shouldDetectActiveClaim(ClaimStatus status) {

        createWithStatus(status);

        boolean exists = claimRepository
                .existsByItemIdAndClaimantIdAndStatusIn(
                        found.getId(),
                        claimant.getId(),
                        ACTIVE_STATUSES
                );

        assertThat(exists).isTrue();
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {
                    "REJECTED",
                    "CANCELLED",
                    "COMPLETED"
            }
    )
    @DisplayName("Pasif talepler aktif kabul edilmemeli")
    void shouldIgnoreInactiveClaims(ClaimStatus status) {

        createWithStatus(status);

        boolean exists = claimRepository
                .existsByItemIdAndClaimantIdAndStatusIn(
                        found.getId(),
                        claimant.getId(),
                        ACTIVE_STATUSES
                );

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Başka öğrencinin talebi mükerrer sayılmamalı")
    void shouldNotMatchOtherStudentClaim() {

        saveClaim();

        boolean exists = claimRepository
                .existsByItemIdAndClaimantIdAndStatusIn(
                        found.getId(),
                        secondClaimant.getId(),
                        ACTIVE_STATUSES
                );

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Başka ilanın talebi mükerrer sayılmamalı")
    void shouldNotMatchOtherItemClaim() {

        saveClaim();

        boolean exists = claimRepository
                .existsByItemIdAndClaimantIdAndStatusIn(
                        lost.getId(),
                        claimant.getId(),
                        ACTIVE_STATUSES
                );

        assertThat(exists).isFalse();
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("İlan ve durum üzerinden talep sorgulanabilmeli")
    void shouldFindByItemAndStatus(ClaimStatus status) {

        createWithStatus(status);

        assertThat(
                claimRepository.existsByItemIdAndStatus(
                        found.getId(),
                        status
                )
        ).isTrue();
    }

    @Test
    @DisplayName("Onaylanmış talep yoksa false dönmeli")
    void shouldReturnFalseWithoutApproval() {

        saveClaim();

        assertThat(
                claimRepository.existsByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isFalse();
    }

    @Test
    @DisplayName("Bekleyen talepler kimliğe göre sıralanmalı")
    void shouldFindPendingClaimsInAscendingOrder() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        List<Claim> claims = claimRepository
                .findByItemIdAndStatusOrderByIdAsc(
                        found.getId(),
                        ClaimStatus.PENDING
                );

        assertThat(claims)
                .extracting(Claim::getId)
                .containsExactly(
                        first.getId(),
                        second.getId()
                );
    }

    @Test
    @DisplayName("İptal edilen talep bekleyen listesine girmemeli")
    void shouldExcludeCancelledClaimsFromPendingList() {

        createWithStatus(ClaimStatus.CANCELLED);

        Claim pending = saveClaim();

        List<Claim> claims = claimRepository
                .findByItemIdAndStatusOrderByIdAsc(
                        found.getId(),
                        ClaimStatus.PENDING
                );

        assertThat(claims)
                .extracting(Claim::getId)
                .containsExactly(pending.getId());
    }

    @Test
    @DisplayName("Talep bulunmayan ilan boş liste dönmeli")
    void shouldReturnEmptyPendingList() {

        assertThat(
                claimRepository
                        .findByItemIdAndStatusOrderByIdAsc(
                                found.getId(),
                                ClaimStatus.PENDING
                        )
        ).isEmpty();
    }

    @Test
    @DisplayName("İlana ait toplam talep sayısı doğru olmalı")
    void shouldCountClaimsByItem() {

        createWithStatus(ClaimStatus.CANCELLED);

        saveClaim();

        saveClaim(secondClaimant.getId());

        assertThat(
                claimRepository.countByItemId(
                        found.getId()
                )
        ).isEqualTo(3L);
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("Duruma göre talep sayısı doğru olmalı")
    void shouldCountClaimsByStatus(ClaimStatus status) {

        createWithStatus(status);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        status
                )
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("Talep olmayan ilan için sayı sıfır olmalı")
    void shouldReturnZeroForEmptyItem() {

        assertThat(
                claimRepository.countByItemId(
                        found.getId()
                )
        ).isZero();
    }

    @Test
    @DisplayName("Toplam talep sayısı güncellenmeli")
    void shouldIncreaseTotalClaimCount() {

        long before = claimRepository.count();

        saveClaim();

        saveClaim(secondClaimant.getId());

        assertThat(claimRepository.count())
                .isEqualTo(before + 2);
    }

    @Test
    @DisplayName("FR-51 Öğrencinin talepleri ayrı listelenmeli")
    void shouldListOnlyClaimantClaims() {

        Claim own = saveClaim();

        saveClaim(secondClaimant.getId());

        Page<Claim> page = claimRepository.findByClaimantId(
                claimant.getId(),
                pageRequest(0, 20)
        );

        assertThat(page.getTotalElements()).isEqualTo(1L);

        assertThat(page.getContent())
                .extracting(Claim::getId)
                .containsExactly(own.getId());

        assertThat(page.getContent())
                .allMatch(
                        claim -> claim.getClaimantId()
                                .equals(claimant.getId())
                );
    }

    @Test
    @DisplayName("Öğrenci geçmiş taleplerini listeleyebilmeli")
    void shouldIncludePreviousClaimHistory() {

        Claim cancelled = createWithStatus(
                ClaimStatus.CANCELLED
        );

        Claim rejected = createWithStatus(
                ClaimStatus.REJECTED
        );

        Claim pending = saveClaim();

        Page<Claim> page = claimRepository.findByClaimantId(
                claimant.getId(),
                pageRequest(0, 20)
        );

        assertThat(page.getTotalElements()).isEqualTo(3L);

        assertThat(page.getContent())
                .extracting(Claim::getId)
                .containsExactly(
                        pending.getId(),
                        rejected.getId(),
                        cancelled.getId()
                );
    }

    @Test
    @DisplayName("Talebi olmayan öğrenci boş sayfa almalı")
    void shouldReturnEmptyClaimantPage() {

        saveClaim();

        Page<Claim> page = claimRepository.findByClaimantId(
                secondClaimant.getId(),
                pageRequest(0, 20)
        );

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }

    @Test
    @DisplayName("Öğrencinin talepleri sayfalanabilmeli")
    void shouldPaginateClaimantHistory() {

        Claim first = createWithStatus(
                ClaimStatus.CANCELLED
        );

        Claim second = createWithStatus(
                ClaimStatus.REJECTED
        );

        Claim third = saveClaim();

        Page<Claim> firstPage =
                claimRepository.findByClaimantId(
                        claimant.getId(),
                        pageRequest(0, 2)
                );

        Page<Claim> secondPage =
                claimRepository.findByClaimantId(
                        claimant.getId(),
                        pageRequest(1, 2)
                );

        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(3L);

        assertThat(firstPage.isFirst()).isTrue();
        assertThat(firstPage.isLast()).isFalse();

        assertThat(firstPage.getContent())
                .extracting(Claim::getId)
                .containsExactly(
                        third.getId(),
                        second.getId()
                );

        assertThat(secondPage.isLast()).isTrue();

        assertThat(secondPage.getContent())
                .extracting(Claim::getId)
                .containsExactly(first.getId());
    }

    @Test
    @DisplayName("Son sayfadan sonraki sorgu boş dönmeli")
    void shouldReturnEmptyPageBeyondLastPage() {

        saveClaim();

        Page<Claim> page =
                claimRepository.findByClaimantId(
                        claimant.getId(),
                        pageRequest(10, 20)
                );

        assertThat(page.getContent()).isEmpty();

        assertThat(page.getTotalElements()).isEqualTo(1L);
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("Görevli durum bazında talepleri filtreleyebilmeli")
    void shouldFilterByStatus(ClaimStatus status) {

        Claim saved = createWithStatus(status);

        Page<Claim> page = claimRepository.findByStatus(
                status,
                pageRequest(0, 100)
        );

        assertThat(page.getContent())
                .allMatch(claim -> claim.getStatus() == status);

        assertThat(page.getContent())
                .extracting(Claim::getId)
                .contains(saved.getId());
    }

    @Test
    @DisplayName("FR-53 Tüm talepler sayfalı listelenebilmeli")
    void shouldListAllClaimsWithPagination() {

        long before = claimRepository.count();

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        Page<Claim> page = claimRepository.findAll(
                pageRequest(0, 2)
        );

        assertThat(page.getTotalElements())
                .isEqualTo(before + 2);

        assertThat(page.getContent())
                .extracting(Claim::getId)
                .containsExactly(
                        second.getId(),
                        first.getId()
                );
    }
}