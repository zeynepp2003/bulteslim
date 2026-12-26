package com.bulteslim.claim;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.dao.DataIntegrityViolationException;

import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;

@DisplayName("Teslim talebi transaction geri alma testleri")
class ClaimRollbackIT extends ClaimTransactionFixture {

    private Map<String, Object> readClaim(Long id) {

        return jdbc.queryForMap(
                """
                SELECT id,
                    item_id,
                    claimant_id,
                    ownership_description,
                    status,
                    rejection_reason,
                    reviewed_by,
                    reviewed_at,
                    cancelled_at,
                    created_at,
                    updated_at,
                    version
                FROM claims
                WHERE id = ?
                """,
                id
        );
    }

    private void assertItemUnchanged(long version) {

        Item item = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(item.getVersion())
                .isEqualTo(version);

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    private long currentItemVersion() {

        return itemRepository
                .findById(found.getId())
                .orElseThrow()
                .getVersion();
    }

    private void assertCreationRollback(
            String description,
            RuntimeException failure
    ) {

        long before = claimCount();

        long itemVersion = currentItemVersion();

        AtomicReference<Long> insertedId =
                new AtomicReference<>();

        doAnswer(invocation -> {

            Long claimId = invocation.getArgument(1);

            insertedId.set(claimId);

            assertThat(databaseStatus(claimId))
                    .isEqualTo("PENDING");

            assertThat(claimCount())
                    .isEqualTo(before + 1);

            throw failure;

        }).when(auditLogService)
                .logClaimCreation(
                        eq(claimant.getId()),
                        anyLong(),
                        eq(found.getId())
                );

        assertThatThrownBy(
                () -> claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        new ClaimRequest(description)
                )
        )
                .isInstanceOf(failure.getClass())
                .hasMessage(failure.getMessage());

        assertThat(insertedId.get()).isNotNull();

        assertThat(
                claimRepository.findById(insertedId.get())
        ).isEmpty();

        assertThat(claimCount()).isEqualTo(before);

        assertItemUnchanged(itemVersion);

        verify(auditLogService)
                .logClaimCreation(
                        claimant.getId(),
                        insertedId.get(),
                        found.getId()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    private void assertCancellationRollback(
            RuntimeException failure
    ) {

        ClaimResponse created = createClaim();

        clearInvocations(auditLogService);

        Map<String, Object> before =
                readClaim(created.id());

        long itemVersion = currentItemVersion();

        long countBefore = claimCount();

        doAnswer(invocation -> {

            Long claimId = invocation.getArgument(1);

            Map<String, Object> changed =
                    readClaim(claimId);

            assertThat(changed.get("status"))
                    .isEqualTo("CANCELLED");

            assertThat(changed.get("cancelled_at"))
                    .isNotNull();

            assertThat(changed.get("version"))
                    .isEqualTo(created.version() + 1);

            throw failure;

        }).when(auditLogService)
                .logClaimCancellation(
                        claimant.getId(),
                        created.id()
                );

        assertThatThrownBy(
                () -> cancelClaim(created)
        )
                .isInstanceOf(failure.getClass())
                .hasMessage(failure.getMessage());

        Map<String, Object> after =
                readClaim(created.id());

        assertThat(after).isEqualTo(before);

        assertThat(after.get("status"))
                .isEqualTo("PENDING");

        assertThat(after.get("cancelled_at")).isNull();

        assertThat(after.get("version"))
                .isEqualTo(created.version());

        assertThat(claimCount())
                .isEqualTo(countBefore);

        assertItemUnchanged(itemVersion);

        verify(auditLogService)
                .logClaimCancellation(
                        claimant.getId(),
                        created.id()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("Denetim hatasında talep oluşturma geri alınmalı")
    void shouldRollbackCreationOnAuditFailure() {

        assertCreationRollback(
                DESCRIPTION,
                new IllegalStateException(
                        "Denetim kaydı oluşturulamadı."
                )
        );
    }

    @Test
    @DisplayName("Veri bütünlüğü hatasında oluşturma geri alınmalı")
    void shouldRollbackCreationOnIntegrityFailure() {

        assertCreationRollback(
                DESCRIPTION,
                new DataIntegrityViolationException(
                        "Denetim veri bütünlüğü hatası"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 100, 500, 999, 1000})
    @DisplayName("Farklı açıklama uzunluklarında rollback çalışmalı")
    void shouldRollbackCreationAtBoundaries(int length) {

        assertCreationRollback(
                "a".repeat(length),
                new IllegalStateException(
                        "Denetim hatası"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Cüzdanımın içerisinde öğrenci kartım vardır.",
            "Çantanın ön cebinde kırmızı kalem bulunmaktadır.",
            "Eşyanın üzerinde bana ait özel bir işaret vardır."
    })
    @DisplayName("Türkçe açıklamalarda oluşturma geri alınmalı")
    void shouldRollbackTurkishDescriptions(
            String description
    ) {

        assertCreationRollback(
                description,
                new IllegalStateException(
                        "Denetim kaydı oluşturulamadı."
                )
        );
    }

    @Test
    @DisplayName("Denetim hatasında iptal geri alınmalı")
    void shouldRollbackCancellationOnAuditFailure() {

        assertCancellationRollback(
                new IllegalStateException(
                        "İptal denetim kaydı oluşturulamadı."
                )
        );
    }

    @Test
    @DisplayName("Veri bütünlüğü hatasında iptal geri alınmalı")
    void shouldRollbackCancellationOnIntegrityFailure() {

        assertCancellationRollback(
                new DataIntegrityViolationException(
                        "İptal denetim veri bütünlüğü hatası"
                )
        );
    }

    @Test
    @DisplayName("Başarısız oluşturma diğer öğrencinin talebini etkilememeli")
    void shouldPreserveOtherClaimOnCreationFailure() {

        Claim existing = saveClaim(
                secondClaimant.getId()
        );

        Map<String, Object> before =
                readClaim(existing.getId());

        assertCreationRollback(
                DESCRIPTION,
                new IllegalStateException(
                        "Denetim kaydı başarısız"
                )
        );

        assertThat(readClaim(existing.getId()))
                .isEqualTo(before);

        assertThat(claimCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Başarısız iptal diğer öğrencinin talebini etkilememeli")
    void shouldPreserveOtherClaimOnCancellationFailure() {

        Claim existing = saveClaim(
                secondClaimant.getId()
        );

        Map<String, Object> before =
                readClaim(existing.getId());

        assertCancellationRollback(
                new IllegalStateException(
                        "İptal işlemi başarısız"
                )
        );

        assertThat(readClaim(existing.getId()))
                .isEqualTo(before);

        assertThat(claimCount()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Başarısız oluşturma sonrasında tekrar denenebilmeli")
    void shouldAllowRetryAfterCreationRollback() {

        doAnswer(invocation -> {

            throw new IllegalStateException(
                    "Geçici denetim hatası"
            );

        }).doNothing()
                .when(auditLogService)
                .logClaimCreation(
                        eq(claimant.getId()),
                        anyLong(),
                        eq(found.getId())
                );

        assertThatThrownBy(this::createClaim)
                .isInstanceOf(IllegalStateException.class);

        assertThat(claimCount()).isZero();

        ClaimResponse retry = createClaim();

        assertThat(retry.status())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(claimCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Başarısız iptal sonrasında tekrar denenebilmeli")
    void shouldAllowRetryAfterCancellationRollback() {

        ClaimResponse created = createClaim();

        doAnswer(invocation -> {

            throw new IllegalStateException(
                    "Geçici iptal hatası"
            );

        }).doNothing()
                .when(auditLogService)
                .logClaimCancellation(
                        claimant.getId(),
                        created.id()
                );

        assertThatThrownBy(
                () -> cancelClaim(created)
        ).isInstanceOf(IllegalStateException.class);

        assertThat(databaseStatus(created.id()))
                .isEqualTo("PENDING");

        ClaimResponse retry = cancelClaim(created);

        assertThat(retry.status())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(retry.version()).isEqualTo(1L);
    }
}