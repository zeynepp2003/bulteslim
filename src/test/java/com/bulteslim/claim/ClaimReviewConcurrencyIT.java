package com.bulteslim.claim;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;

import com.bulteslim.exception.StaleItemVersionException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemService;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.RemoveItemRequest;

@DisplayName("Teslim talebi değerlendirme eş zamanlılık testleri")
class ClaimReviewConcurrencyIT extends ClaimTransactionFixture {

    @Autowired
    private ClaimReviewService reviewService;

    @Autowired
    private ItemService itemService;

    private record ReviewResult(

            String operation,
            Long actorId,
            Long claimId,
            RuntimeException failure

    ) {

        boolean successful() {

            return failure == null;
        }
    }

    private List<ReviewResult> executeRequests(
            int requestCount,
            IntFunction<ReviewResult> operation
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(requestCount);

        CyclicBarrier barrier =
                new CyclicBarrier(requestCount);

        List<Future<ReviewResult>> futures =
                new ArrayList<>();

        try {

            for (int index = 0; index < requestCount; index++) {

                int current = index;

                futures.add(
                        executor.submit(() -> {

                            barrier.await(
                                    15,
                                    TimeUnit.SECONDS
                            );

                            return operation.apply(current);
                        })
                );
            }

            List<ReviewResult> results = new ArrayList<>();

            for (Future<ReviewResult> future : futures) {

                results.add(
                        future.get(
                                30,
                                TimeUnit.SECONDS
                        )
                );
            }

            return results;

        } finally {

            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(
                            15,
                            TimeUnit.SECONDS
                    )
            ).isTrue();
        }
    }

    private ReviewResult approve(
            Long staffId,
            Long claimId,
            long version
    ) {

        try {

            reviewService.approveClaim(
                    staffId,
                    claimId,
                    version
            );

            return new ReviewResult(
                    "APPROVE",
                    staffId,
                    claimId,
                    null
            );

        } catch (OptimisticLockingFailureException exception) {

            return new ReviewResult(
                    "APPROVE",
                    staffId,
                    claimId,
                    exception
            );
        }
    }

    private ReviewResult reject(
            Long staffId,
            Long claimId,
            long version
    ) {

        try {

            reviewService.rejectClaim(
                    staffId,
                    claimId,
                    version,
                    new RejectClaimRequest(REJECTION_REASON)
            );

            return new ReviewResult(
                    "REJECT",
                    staffId,
                    claimId,
                    null
            );

        } catch (OptimisticLockingFailureException exception) {

            return new ReviewResult(
                    "REJECT",
                    staffId,
                    claimId,
                    exception
            );
        }
    }

    private ReviewResult cancel(
            Long claimId,
            long version
    ) {

        try {

            claimService.cancelClaim(
                    claimant.getId(),
                    claimId,
                    version
            );

            return new ReviewResult(
                    "CANCEL",
                    claimant.getId(),
                    claimId,
                    null
            );

        } catch (OptimisticLockingFailureException exception) {

            return new ReviewResult(
                    "CANCEL",
                    claimant.getId(),
                    claimId,
                    exception
            );
        }
    }

    private ReviewResult remove(long itemVersion) {

        try {

            itemService.removeItemByStaff(
                    otherStaff.getId(),
                    found.getId(),
                    itemVersion,
                    new RemoveItemRequest(REJECTION_REASON)
            );

            return new ReviewResult(
                    "REMOVE",
                    otherStaff.getId(),
                    null,
                    null
            );

        } catch (StaleItemVersionException exception) {

            return new ReviewResult(
                    "REMOVE",
                    otherStaff.getId(),
                    null,
                    exception
            );
        }
    }

    private ReviewResult singleWinner(
            List<ReviewResult> results
    ) {

        List<ReviewResult> successes = results.stream()
                .filter(ReviewResult::successful)
                .toList();

        assertThat(successes).hasSize(1);

        assertThat(results.stream()
                .filter(result -> !result.successful())
                .toList())
                .hasSize(results.size() - 1);

        return successes.get(0);
    }

    private Item currentItem() {

        return itemRepository
                .findById(found.getId())
                .orElseThrow();
    }

    private Claim currentClaim(Long claimId) {

        return claimRepository
                .findById(claimId)
                .orElseThrow();
    }

    private void assertReceiptPreserved() {

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6, 8})
    @DisplayName("Aynı talep yalnızca bir kez onaylanabilmeli")
    void shouldPreventConcurrentApproval(
            int requestCount
    ) throws Exception {

        Claim claim = saveClaim();

        long initialVersion = currentItem().getVersion();

        List<ReviewResult> results = executeRequests(
                requestCount,
                index -> approve(
                        index % 2 == 0
                                ? staff.getId()
                                : otherStaff.getId(),
                        claim.getId(),
                        claim.getVersion()
                )
        );

        ReviewResult winner = singleWinner(results);

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(saved.getReviewedBy())
                .isEqualTo(winner.actorId());

        assertThat(saved.getVersion()).isEqualTo(1L);

        assertThat(saved.getReviewedAt()).isNotNull();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertThat(currentItem().getVersion())
                .isEqualTo(initialVersion + 1);

        assertThat(claimCount()).isEqualTo(1L);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimApproval(
                        winner.actorId(),
                        claim.getId()
                );

        verify(auditLogService)
                .logItemReservation(
                        winner.actorId(),
                        found.getId()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4, 6, 8})
    @DisplayName("FR-59 Farklı taleplerden yalnızca biri onaylanmalı")
    void shouldPreventConcurrentApprovalOfDifferentClaims(
            int requestCount
    ) throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        List<ReviewResult> results = executeRequests(
                requestCount,
                index -> {

                    boolean firstRequest = index % 2 == 0;

                    return approve(
                            firstRequest
                                    ? staff.getId()
                                    : otherStaff.getId(),
                            firstRequest
                                    ? first.getId()
                                    : second.getId(),
                            0L
                    );
                }
        );

        ReviewResult winner = singleWinner(results);

        Long rejectedId = winner.claimId().equals(first.getId())
                ? second.getId()
                : first.getId();

        Claim approved = currentClaim(winner.claimId());

        Claim rejected = currentClaim(rejectedId);

        assertThat(approved.getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(approved.getReviewedBy())
                .isEqualTo(winner.actorId());

        assertThat(approved.getVersion()).isEqualTo(1L);

        assertThat(rejected.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(rejected.getReviewedBy())
                .isEqualTo(winner.actorId());

        assertThat(rejected.getRejectionReason())
                .isEqualTo(
                        ClaimReviewService.OTHER_CLAIM_APPROVED_REASON
                );

        assertThat(rejected.getVersion()).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.REJECTED
                )
        ).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isZero();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimApproval(
                        winner.actorId(),
                        winner.claimId()
                );

        verify(auditLogService)
                .logClaimRejection(
                        winner.actorId(),
                        rejectedId,
                        true
                );

        verify(auditLogService)
                .logItemReservation(
                        winner.actorId(),
                        found.getId()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6, 8})
    @DisplayName("Eş zamanlı ret işlemlerinden yalnızca biri başarılı olmalı")
    void shouldPreventConcurrentRejection(
            int requestCount
    ) throws Exception {

        Claim claim = saveClaim();

        long itemVersion = currentItem().getVersion();

        List<ReviewResult> results = executeRequests(
                requestCount,
                index -> reject(
                        index % 2 == 0
                                ? staff.getId()
                                : otherStaff.getId(),
                        claim.getId(),
                        0L
                )
        );

        ReviewResult winner = singleWinner(results);

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(saved.getReviewedBy())
                .isEqualTo(winner.actorId());

        assertThat(saved.getRejectionReason())
                .isEqualTo(REJECTION_REASON);

        assertThat(saved.getVersion()).isEqualTo(1L);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(currentItem().getVersion())
                .isEqualTo(itemVersion);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimRejection(
                        winner.actorId(),
                        claim.getId(),
                        false
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("Aynı talebin onay ve ret işlemleri çakışmamalı")
    void shouldHandleApprovalAndRejectionRace()
            throws Exception {

        Claim claim = saveClaim();

        List<ReviewResult> results = executeRequests(
                2,
                index -> index == 0
                        ? approve(
                                staff.getId(),
                                claim.getId(),
                                0L
                        )
                        : reject(
                                otherStaff.getId(),
                                claim.getId(),
                                0L
                        )
        );

        ReviewResult winner = singleWinner(results);

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getVersion()).isEqualTo(1L);

        assertThat(saved.getReviewedBy())
                .isEqualTo(winner.actorId());

        if ("APPROVE".equals(winner.operation())) {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.APPROVED);

            assertThat(saved.getRejectionReason()).isNull();

            assertThat(currentItem().getStatus())
                    .isEqualTo(ItemStatus.RESERVED);

            verify(auditLogService)
                    .logClaimApproval(
                            staff.getId(),
                            claim.getId()
                    );

            verify(auditLogService)
                    .logItemReservation(
                            staff.getId(),
                            found.getId()
                    );

        } else {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.REJECTED);

            assertThat(saved.getRejectionReason())
                    .isEqualTo(REJECTION_REASON);

            assertThat(currentItem().getStatus())
                    .isEqualTo(ItemStatus.RECEIVED);

            verify(auditLogService)
                    .logClaimRejection(
                            otherStaff.getId(),
                            claim.getId(),
                            false
                    );
        }

        verifyNoMoreInteractions(auditLogService);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("Öğrenci iptali ile görevli onayı tutarlı sonuçlanmalı")
    void shouldHandleApprovalAndCancellationRace()
            throws Exception {

        Claim claim = saveClaim();

        List<ReviewResult> results = executeRequests(
                2,
                index -> index == 0
                        ? approve(
                                staff.getId(),
                                claim.getId(),
                                0L
                        )
                        : cancel(claim.getId(), 0L)
        );

        ReviewResult winner = singleWinner(results);

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getVersion()).isEqualTo(1L);

        if ("APPROVE".equals(winner.operation())) {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.APPROVED);

            assertThat(saved.getCancelledAt()).isNull();

            assertThat(saved.getReviewedBy())
                    .isEqualTo(staff.getId());

            assertThat(currentItem().getStatus())
                    .isEqualTo(ItemStatus.RESERVED);

            verify(auditLogService)
                    .logClaimApproval(
                            staff.getId(),
                            claim.getId()
                    );

            verify(auditLogService)
                    .logItemReservation(
                            staff.getId(),
                            found.getId()
                    );

        } else {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.CANCELLED);

            assertThat(saved.getCancelledAt()).isNotNull();

            assertThat(saved.getReviewedBy()).isNull();

            assertThat(currentItem().getStatus())
                    .isEqualTo(ItemStatus.RECEIVED);

            verify(auditLogService)
                    .logClaimCancellation(
                            claimant.getId(),
                            claim.getId()
                    );
        }

        verifyNoMoreInteractions(auditLogService);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("Öğrenci iptali ile görevli reddi tutarlı sonuçlanmalı")
    void shouldHandleRejectionAndCancellationRace()
            throws Exception {

        Claim claim = saveClaim();

        List<ReviewResult> results = executeRequests(
                2,
                index -> index == 0
                        ? reject(
                                staff.getId(),
                                claim.getId(),
                                0L
                        )
                        : cancel(claim.getId(), 0L)
        );

        ReviewResult winner = singleWinner(results);

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getVersion()).isEqualTo(1L);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        if ("REJECT".equals(winner.operation())) {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.REJECTED);

            assertThat(saved.getCancelledAt()).isNull();

            assertThat(saved.getRejectionReason())
                    .isEqualTo(REJECTION_REASON);

            verify(auditLogService)
                    .logClaimRejection(
                            staff.getId(),
                            claim.getId(),
                            false
                    );

        } else {

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.CANCELLED);

            assertThat(saved.getCancelledAt()).isNotNull();

            assertThat(saved.getReviewedBy()).isNull();

            verify(auditLogService)
                    .logClaimCancellation(
                            claimant.getId(),
                            claim.getId()
                    );
        }

        verifyNoMoreInteractions(auditLogService);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("BR-38 İlan kaldırma ile onay tutarlı sonuçlanmalı")
    void shouldHandleRemovalAndApprovalRace()
            throws Exception {

        Claim claim = saveClaim();

        long itemVersion = currentItem().getVersion();

        List<ReviewResult> results = executeRequests(
                2,
                index -> index == 0
                        ? approve(
                                staff.getId(),
                                claim.getId(),
                                0L
                        )
                        : remove(itemVersion)
        );

        ReviewResult winner = singleWinner(results);

        Item item = currentItem();

        Claim saved = currentClaim(claim.getId());

        assertThat(saved.getVersion()).isEqualTo(1L);

        assertThat(item.getVersion())
                .isEqualTo(itemVersion + 1);

        if ("APPROVE".equals(winner.operation())) {

            assertThat(item.getStatus())
                    .isEqualTo(ItemStatus.RESERVED);

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.APPROVED);

            verify(auditLogService)
                    .logClaimApproval(
                            staff.getId(),
                            claim.getId()
                    );

            verify(auditLogService)
                    .logItemReservation(
                            staff.getId(),
                            found.getId()
                    );

        } else {

            assertThat(item.getStatus())
                    .isEqualTo(ItemStatus.REMOVED);

            assertThat(saved.getStatus())
                    .isEqualTo(ClaimStatus.REJECTED);

            assertThat(saved.getRejectionReason())
                    .isEqualTo(
                            ClaimReviewService.ITEM_REMOVED_REASON
                    );

            verify(auditLogService)
                    .logClaimRejection(
                            otherStaff.getId(),
                            claim.getId(),
                            true
                    );

            verify(auditLogService)
                    .logItemRemoval(
                            otherStaff.getId(),
                            found.getId(),
                            ItemStatus.RECEIVED,
                            REJECTION_REASON
                    );
        }

        verifyNoMoreInteractions(auditLogService);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("Farklı talepler aynı anda manuel reddedilebilmeli")
    void shouldAllowIndependentRejections()
            throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        List<ReviewResult> results = executeRequests(
                2,
                index -> index == 0
                        ? reject(
                                staff.getId(),
                                first.getId(),
                                0L
                        )
                        : reject(
                                otherStaff.getId(),
                                second.getId(),
                                0L
                        )
        );

        assertThat(results)
                .allMatch(ReviewResult::successful);

        assertThat(databaseStatus(first.getId()))
                .isEqualTo("REJECTED");

        assertThat(databaseStatus(second.getId()))
                .isEqualTo("REJECTED");

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        verify(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        first.getId(),
                        false
                );

        verify(auditLogService)
                .logClaimRejection(
                        otherStaff.getId(),
                        second.getId(),
                        false
                );

        verifyNoMoreInteractions(auditLogService);

        assertReceiptPreserved();
    }
}