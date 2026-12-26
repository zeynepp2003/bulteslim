package com.bulteslim.claim;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.DuplicateClaimException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.validation.ConstraintViolationException;

@Transactional
@DisplayName("Teslim talebi servis entegrasyon testleri")
class ClaimServiceIT extends ClaimFixture {

    @Autowired
    private ClaimService claimService;

    private ClaimRequest request() {

        return new ClaimRequest(DESCRIPTION);
    }

    private ClaimResponse create() {

        return claimService.createClaim(
                claimant.getId(),
                found.getId(),
                request()
        );
    }

    private ClaimResponse cancel(ClaimResponse claim) {

        return claimService.cancelClaim(
                claimant.getId(),
                claim.id(),
                claim.version()
        );
    }

    private long auditCount(
            Long claimId,
            String action
    ) {

        Long count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = ?
                """,
                Long.class,
                claimId,
                action
        );

        return count == null ? 0L : count;
    }

    @Test
    @DisplayName("FR-45 Öğrenci teslim talebi oluşturabilmeli")
    void shouldCreateClaim() {

        ClaimResponse response = create();

        assertThat(response.id()).isPositive();

        assertThat(response.itemId())
                .isEqualTo(found.getId());

        assertThat(response.claimantId())
                .isEqualTo(claimant.getId());

        assertThat(response.ownershipDescription())
                .isEqualTo(DESCRIPTION);

        assertThat(response.status())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(response.version()).isZero();

        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();

        assertThat(response.reviewedAt()).isNull();
        assertThat(response.reviewedBy()).isNull();
        assertThat(response.cancelledAt()).isNull();
        assertThat(response.rejectionReason()).isNull();
    }

    @Test
    @DisplayName("Talep veritabanına kaydedilmeli")
    void shouldPersistClaim() {

        ClaimResponse response = create();

        manager.clear();

        Claim saved = claimRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(saved.getClaimantId())
                .isEqualTo(claimant.getId());

        assertThat(saved.getOwnershipDescription())
                .isEqualTo(DESCRIPTION);
    }

    @Test
    @DisplayName("Talep oluşturulunca ilan durumu değişmemeli")
    void shouldPreserveItemStatus() {

        create();

        manager.clear();

        Item item = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 999, 1000})
    @DisplayName("Geçerli açıklama sınırları kabul edilmeli")
    void shouldAcceptDescriptionBoundaries(int length) {

        String description = "a".repeat(length);

        ClaimResponse response =
                claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        new ClaimRequest(description)
                );

        assertThat(response.ownershipDescription())
                .isEqualTo(description);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 19, 1001})
    @DisplayName("Geçersiz açıklama sınırları reddedilmeli")
    void shouldRejectDescriptionBoundaries(int length) {

        ClaimRequest invalid = new ClaimRequest(
                "a".repeat(length)
        );

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isZero();
    }

    @Test
    @DisplayName("NULL istek reddedilmeli")
    void shouldRejectNullRequest() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL sahiplik açıklaması reddedilmeli")
    void shouldRejectNullOwnershipDescription() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        new ClaimRequest(null)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz öğrenci kimliği reddedilmeli")
    void shouldRejectInvalidStudentId(Long id) {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        id,
                        found.getId(),
                        request()
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(Long id) {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        id,
                        request()
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("BR-53 Öğrenci dışındaki roller talep oluşturamamalı")
    void shouldRejectNonStudent(Role role) {

        AppUser user = createUser(role);

        assertThatThrownBy(
                () -> claimService.createClaim(
                        user.getId(),
                        found.getId(),
                        request()
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isZero();
    }

    @Test
    @DisplayName("BR-53 Pasif öğrenci talep oluşturamamalı")
    void shouldRejectInactiveStudent() {

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertThatThrownBy(this::create)
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan öğrenci talep oluşturamamalı")
    void shouldRejectMissingStudent() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        Long.MAX_VALUE,
                        found.getId(),
                        request()
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan ilana talep oluşturulamamalı")
    void shouldRejectMissingItem() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        Long.MAX_VALUE,
                        request()
                )
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    @DisplayName("FR-47 Öğrenci kendi ilanına talep gönderememeli")
    void shouldRejectOwnItem() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        student.getId(),
                        found.getId(),
                        request()
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isZero();
    }

    @Test
    @DisplayName("FR-48 Kayıp ilana talep oluşturulamamalı")
    void shouldRejectLostItem() {

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        lost.getId(),
                        request()
                )
        ).isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("Teslim alınmamış bulunan eşya reddedilmeli")
    void shouldRejectUnreceivedFoundItem() {

        Item active = createItem(ItemType.FOUND);

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        active.getId(),
                        request()
                )
        ).isInstanceOf(InvalidClaimStateException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"RESERVED", "DELIVERED"})
    @DisplayName("FR-64 Talebe kapalı ilan reddedilmeli")
    void shouldRejectUnavailableItem(String status) {

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                status,
                found.getId()
        );

        manager.clear();

        assertThatThrownBy(this::create)
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("FR-64 Kaldırılmış ilan reddedilmeli")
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

        manager.clear();

        assertThatThrownBy(this::create)
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("FR-49 Mükerrer aktif talep engellenmeli")
    void shouldPreventDuplicateClaim() {

        ClaimResponse first = create();

        assertThatThrownBy(this::create)
                .isInstanceOf(DuplicateClaimException.class);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(1L);

        assertThat(
                auditCount(first.id(), "CLAIM_CREATED")
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-60 Farklı öğrenciler aynı ilana talep gönderebilmeli")
    void shouldAllowDifferentStudents() {

        ClaimResponse first = create();

        ClaimResponse second = claimService.createClaim(
                secondClaimant.getId(),
                found.getId(),
                request()
        );

        assertThat(first.id()).isNotEqualTo(second.id());

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(2L);

        assertThat(second.claimantId())
                .isEqualTo(secondClaimant.getId());
    }

    @Test
    @DisplayName("BR-59 İptal sonrası yeni talep oluşturulabilmeli")
    void shouldAllowNewClaimAfterCancellation() {

        ClaimResponse first = create();

        cancel(first);

        ClaimResponse second = create();

        assertThat(second.id()).isNotEqualTo(first.id());

        assertThat(second.status())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(2L);
    }

    @Test
    @DisplayName("BR-59 Ret sonrası yeni talep oluşturulabilmeli")
    void shouldAllowNewClaimAfterRejection() {

        Claim first = saveClaim();

        first.reject(staff.getId(), REJECTION_REASON);

        claimRepository.saveAndFlush(first);

        ClaimResponse second = create();

        assertThat(second.id())
                .isNotEqualTo(first.getId());

        assertThat(second.status())
                .isEqualTo(ClaimStatus.PENDING);
    }

    @Test
    @DisplayName("FR-52 Öğrenci kendi talebini iptal edebilmeli")
    void shouldCancelOwnClaim() {

        ClaimResponse created = create();

        ClaimResponse cancelled = cancel(created);

        assertThat(cancelled.id()).isEqualTo(created.id());

        assertThat(cancelled.status())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(cancelled.cancelledAt()).isNotNull();

        assertThat(cancelled.reviewedAt()).isNull();

        assertThat(cancelled.reviewedBy()).isNull();

        assertThat(cancelled.rejectionReason()).isNull();

        assertThat(cancelled.version())
                .isEqualTo(created.version() + 1);
    }

    @Test
    @DisplayName("İptal işlemi veritabanına kaydedilmeli")
    void shouldPersistCancellation() {

        ClaimResponse created = create();

        cancel(created);

        manager.clear();

        Claim saved = claimRepository
                .findById(created.id())
                .orElseThrow();

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(saved.getCancelledAt()).isNotNull();

        assertThat(saved.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("İptal işlemi ilan durumunu değiştirmemeli")
    void shouldPreserveItemAfterCancellation() {

        ClaimResponse created = create();

        cancel(created);

        manager.clear();

        Item item = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Başka öğrenci talebi iptal edememeli")
    void shouldPreventCancellationByOtherStudent() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        secondClaimant.getId(),
                        created.id(),
                        created.version()
                )
        ).isInstanceOf(ClaimNotFoundException.class);

        assertThat(databaseStatus(created.id()))
                .isEqualTo("PENDING");

        assertThat(
                auditCount(created.id(), "CLAIM_CANCELLED")
        ).isZero();
    }

    @Test
    @DisplayName("İlan sahibi başkasının talebini iptal edememeli")
    void shouldPreventCancellationByItemOwner() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        student.getId(),
                        created.id(),
                        created.version()
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Görevli ve yönetici öğrenci talebini iptal edememeli")
    void shouldRejectCancellationByNonStudent(Role role) {

        ClaimResponse created = create();

        AppUser user = createUser(role);

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        user.getId(),
                        created.id(),
                        created.version()
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif öğrenci talebini iptal edememeli")
    void shouldRejectCancellationByInactiveStudent() {

        ClaimResponse created = create();

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertThatThrownBy(() -> cancel(created))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan talep iptal edilememeli")
    void shouldRejectMissingClaimCancellation() {

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        claimant.getId(),
                        Long.MAX_VALUE,
                        0L
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    @DisplayName("Eski sürümle iptal engellenmeli")
    void shouldRejectStaleCancellationVersion() {

        ClaimResponse created = create();

        ClaimResponse cancelled = cancel(created);

        assertThatThrownBy(
                () -> cancel(created)
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );

        assertThat(databaseStatus(cancelled.id()))
                .isEqualTo("CANCELLED");

        assertThat(
                auditCount(cancelled.id(), "CLAIM_CANCELLED")
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("İptal edilen talep tekrar iptal edilememeli")
    void shouldRejectRepeatedCancellation() {

        ClaimResponse cancelled = cancel(create());

        assertThatThrownBy(() -> cancel(cancelled))
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, -10L})
    @DisplayName("Negatif sürüm reddedilmeli")
    void shouldRejectNegativeVersion(Long version) {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        claimant.getId(),
                        created.id(),
                        version
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL sürüm reddedilmeli")
    void shouldRejectNullVersion() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        claimant.getId(),
                        created.id(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            names = {"APPROVED", "REJECTED", "COMPLETED"}
    )
    @DisplayName("Beklemeyen talep iptal edilememeli")
    void shouldRejectCancellationForReviewedClaim(
            ClaimStatus status
    ) {

        Claim claim = saveClaim();

        if (status == ClaimStatus.REJECTED) {

            claim.reject(staff.getId(), REJECTION_REASON);

        } else {

            claim.approve(staff.getId());
        }

        claimRepository.saveAndFlush(claim);

        if (status == ClaimStatus.COMPLETED) {

            claim.complete();

            claimRepository.saveAndFlush(claim);
        }

        assertThatThrownBy(
                () -> claimService.cancelClaim(
                        claimant.getId(),
                        claim.getId(),
                        claim.getVersion()
                )
        ).isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("FR-51 Öğrenci yalnızca kendi taleplerini görmeli")
    void shouldListOnlyOwnClaims() {

        ClaimResponse own = create();

        saveClaim(secondClaimant.getId());

        ClaimPageResponse page = claimService.getMyClaims(
                claimant.getId(),
                0,
                20
        );

        assertThat(page.totalElements()).isEqualTo(1L);

        assertThat(page.content())
                .extracting(ClaimResponse::id)
                .containsExactly(own.id());

        assertThat(page.content())
                .allMatch(
                        claim -> claim.claimantId()
                                .equals(claimant.getId())
                );
    }

    @Test
    @DisplayName("Öğrenci geçmiş taleplerini görebilmeli")
    void shouldListClaimHistory() {

        ClaimResponse first = create();

        cancel(first);

        ClaimResponse second = create();

        ClaimPageResponse page = claimService.getMyClaims(
                claimant.getId(),
                0,
                20
        );

        assertThat(page.totalElements()).isEqualTo(2L);

        assertThat(page.content())
                .extracting(ClaimResponse::id)
                .containsExactly(second.id(), first.id());
    }

    @Test
    @DisplayName("Talebi olmayan öğrenci boş liste almalı")
    void shouldReturnEmptyStudentPage() {

        create();

        ClaimPageResponse page = claimService.getMyClaims(
                secondClaimant.getId(),
                0,
                20
        );

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isZero();
        assertThat(page.totalPages()).isZero();
    }

    @Test
    @DisplayName("Öğrenci talepleri sayfalanabilmeli")
    void shouldPaginateStudentClaims() {

        ClaimResponse first = create();

        cancel(first);

        ClaimResponse second = create();

        ClaimPageResponse firstPage =
                claimService.getMyClaims(
                        claimant.getId(),
                        0,
                        1
                );

        ClaimPageResponse secondPage =
                claimService.getMyClaims(
                        claimant.getId(),
                        1,
                        1
                );

        assertThat(firstPage.totalPages()).isEqualTo(2);

        assertThat(firstPage.first()).isTrue();
        assertThat(firstPage.last()).isFalse();

        assertThat(secondPage.first()).isFalse();
        assertThat(secondPage.last()).isTrue();

        assertThat(firstPage.content())
                .extracting(ClaimResponse::id)
                .containsExactly(second.id());

        assertThat(secondPage.content())
                .extracting(ClaimResponse::id)
                .containsExactly(first.id());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptPageSize(int size) {

        ClaimPageResponse page = claimService.getMyClaims(
                claimant.getId(),
                0,
                size
        );

        assertThat(page.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {-10, -1, 0, 101, 1000})
    @DisplayName("Geçersiz sayfa boyutları reddedilmeli")
    void shouldRejectPageSize(int size) {

        assertThatThrownBy(
                () -> claimService.getMyClaims(
                        claimant.getId(),
                        0,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10})
    @DisplayName("Negatif sayfa numarası reddedilmeli")
    void shouldRejectNegativePage(int page) {

        assertThatThrownBy(
                () -> claimService.getMyClaims(
                        claimant.getId(),
                        page,
                        20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci listesine diğer roller erişememeli")
    void shouldProtectStudentList(Role role) {

        AppUser user = createUser(role);

        assertThatThrownBy(
                () -> claimService.getMyClaims(
                        user.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("FR-53 Görevli tüm talepleri listeleyebilmeli")
    void shouldAllowStaffToListClaims() {

        ClaimResponse first = create();

        Claim second = saveClaim(secondClaimant.getId());

        ClaimPageResponse page = claimService.listClaims(
                staff.getId(),
                null,
                0,
                100
        );

        assertThat(page.content())
                .extracting(ClaimResponse::id)
                .contains(first.id(), second.getId());
    }

    @Test
    @DisplayName("Görevli durum filtresi uygulayabilmeli")
    void shouldFilterClaimsForStaff() {

        ClaimResponse cancelled = cancel(create());

        ClaimResponse pending = create();

        ClaimPageResponse page = claimService.listClaims(
                staff.getId(),
                ClaimStatus.PENDING,
                0,
                100
        );

        assertThat(page.content())
                .allMatch(
                        claim -> claim.status()
                                == ClaimStatus.PENDING
                );

        assertThat(page.content())
                .extracting(ClaimResponse::id)
                .contains(pending.id())
                .doesNotContain(cancelled.id());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Görevli listesine yetkisiz erişim engellenmeli")
    void shouldProtectStaffList(Role role) {

        AppUser user = createUser(role);

        assertThatThrownBy(
                () -> claimService.listClaims(
                        user.getId(),
                        null,
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif görevli talepleri listeleyememeli")
    void shouldRejectInactiveStaff() {

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertThatThrownBy(
                () -> claimService.listClaims(
                        staff.getId(),
                        null,
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("FR-63 Öğrenci kendi talebini görebilmeli")
    void shouldReadOwnClaim() {

        ClaimResponse created = create();

        ClaimResponse detail = claimService.getClaim(
                claimant.getId(),
                created.id()
        );

        assertThat(detail.id()).isEqualTo(created.id());

        assertThat(detail.ownershipDescription())
                .isEqualTo(DESCRIPTION);
    }

    @Test
    @DisplayName("FR-54 Görevli sahiplik açıklamasını görebilmeli")
    void shouldAllowStaffToReadClaim() {

        ClaimResponse created = create();

        ClaimResponse detail = claimService.getClaim(
                staff.getId(),
                created.id()
        );

        assertThat(detail.id()).isEqualTo(created.id());

        assertThat(detail.ownershipDescription())
                .isEqualTo(DESCRIPTION);
    }

    @Test
    @DisplayName("FR-63 Başka öğrencinin talebi gizlenmeli")
    void shouldHideClaimFromOtherStudent() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.getClaim(
                        secondClaimant.getId(),
                        created.id()
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    @DisplayName("BR-62 İlan sahibi sahiplik açıklamasını görememeli")
    void shouldHideClaimFromItemOwner() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.getClaim(
                        student.getId(),
                        created.id()
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    @DisplayName("Yönetici talep detayına erişememeli")
    void shouldRejectAdminClaimAccess() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.getClaim(
                        admin.getId(),
                        created.id()
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif öğrenci talep detayına erişememeli")
    void shouldRejectInactiveClaimantAccess() {

        ClaimResponse created = create();

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertThatThrownBy(
                () -> claimService.getClaim(
                        claimant.getId(),
                        created.id()
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan kullanıcı talep detayına erişememeli")
    void shouldRejectMissingUserAccess() {

        ClaimResponse created = create();

        assertThatThrownBy(
                () -> claimService.getClaim(
                        Long.MAX_VALUE,
                        created.id()
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan talep için hata dönmeli")
    void shouldRejectMissingClaim() {

        assertThatThrownBy(
                () -> claimService.getClaim(
                        claimant.getId(),
                        Long.MAX_VALUE
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    @DisplayName("FR-58 Öğrenci ret gerekçesini görebilmeli")
    void shouldExposeRejectionReasonToClaimant() {

        Claim claim = saveClaim();

        claim.reject(staff.getId(), REJECTION_REASON);

        claimRepository.saveAndFlush(claim);

        ClaimResponse detail = claimService.getClaim(
                claimant.getId(),
                claim.getId()
        );

        assertThat(detail.status())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(detail.rejectionReason())
                .isEqualTo(REJECTION_REASON);
    }

    @Test
    @DisplayName("Talep oluşturma denetim kaydı oluşturmalı")
    void shouldAuditClaimCreation() {

        ClaimResponse created = create();

        assertThat(
                auditCount(created.id(), "CLAIM_CREATED")
        ).isEqualTo(1L);

        Long actorId = jdbc.queryForObject(
                """
                SELECT actor_id
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = 'CLAIM_CREATED'
                """,
                Long.class,
                created.id()
        );

        assertThat(actorId).isEqualTo(claimant.getId());
    }

    @Test
    @DisplayName("Talep iptali denetim kaydı oluşturmalı")
    void shouldAuditClaimCancellation() {

        ClaimResponse created = create();

        cancel(created);

        assertThat(
                auditCount(created.id(), "CLAIM_CANCELLED")
        ).isEqualTo(1L);

        Boolean valid = jdbc.queryForObject(
                """
                SELECT old_value ->> 'status' = 'PENDING'
                    AND new_value ->> 'status' = 'CANCELLED'
                    AND actor_id = ?
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = 'CLAIM_CANCELLED'
                """,
                Boolean.class,
                claimant.getId(),
                created.id()
        );

        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Sahiplik açıklaması denetim kayıtlarına yazılmamalı")
    void shouldProtectOwnershipDescriptionInAudit() {

        ClaimResponse created = create();

        cancel(created);

        List<String> logs = jdbc.queryForList(
                """
                SELECT CONCAT(
                    old_value::text,
                    new_value::text,
                    description
                )
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                """,
                String.class,
                created.id()
        );

        assertThat(logs).hasSize(2);

        assertThat(logs).allSatisfy(
                log -> assertThat(log)
                        .doesNotContain(DESCRIPTION)
                        .doesNotContain("ownershipDescription")
                        .doesNotContain("ownership_description")
        );
    }
}