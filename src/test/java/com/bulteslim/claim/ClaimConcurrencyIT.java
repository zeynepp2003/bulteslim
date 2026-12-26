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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.dao.OptimisticLockingFailureException;

import com.bulteslim.exception.DuplicateClaimException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;

@DisplayName("Teslim talebi eş zamanlılık entegrasyon testleri")
class ClaimConcurrencyIT extends ClaimTransactionFixture {

    private record ClaimResult(

            ClaimResponse response,
            RuntimeException failure

    ) {

        boolean successful() {

            return response != null;
        }
    }

    private List<ClaimResult> executeRequests(
            int requestCount,
            IntFunction<ClaimResponse> operation
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(requestCount);

        CyclicBarrier barrier =
                new CyclicBarrier(requestCount);

        List<Future<ClaimResult>> futures =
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

                            try {

                                ClaimResponse response =
                                        operation.apply(current);

                                return new ClaimResult(
                                        response,
                                        null
                                );

                            } catch (
                                    DuplicateClaimException
                                    | OptimisticLockingFailureException
                                    exception
                            ) {

                                return new ClaimResult(
                                        null,
                                        exception
                                );
                            }
                        })
                );
            }

            List<ClaimResult> results = new ArrayList<>();

            for (Future<ClaimResult> future : futures) {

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

    private List<ClaimResult> successfulResults(
            List<ClaimResult> results
    ) {

        return results.stream()
                .filter(ClaimResult::successful)
                .toList();
    }

    private List<ClaimResult> failedResults(
            List<ClaimResult> results
    ) {

        return results.stream()
                .filter(result -> !result.successful())
                .toList();
    }

    private void assertItemPreserved() {

        Item item = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6, 8})
    @DisplayName("BR-58 Aynı öğrencinin yalnızca bir talebi kaydedilmeli")
    void shouldPreventConcurrentDuplicateClaims(
            int requestCount
    ) throws Exception {

        List<ClaimResult> results = executeRequests(
                requestCount,
                index -> claimService.createClaim(
                        claimant.getId(),
                        found.getId(),
                        new ClaimRequest(
                                DESCRIPTION + " İstek " + index
                        )
                )
        );

        List<ClaimResult> successes =
                successfulResults(results);

        List<ClaimResult> failures =
                failedResults(results);

        assertThat(successes).hasSize(1);

        assertThat(failures)
                .hasSize(requestCount - 1);

        assertThat(failures).allSatisfy(
                result -> assertThat(result.failure())
                        .isInstanceOf(
                                DuplicateClaimException.class
                        )
        );

        ClaimResponse winner =
                successes.get(0).response();

        assertThat(claimCount()).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isEqualTo(1L);

        Claim saved = claimRepository
                .findById(winner.id())
                .orElseThrow();

        assertThat(saved.getClaimantId())
                .isEqualTo(claimant.getId());

        assertThat(saved.getOwnershipDescription())
                .isEqualTo(winner.ownershipDescription());

        assertThat(saved.getVersion()).isZero();

        assertItemPreserved();

        verify(auditLogService)
                .logClaimCreation(
                        claimant.getId(),
                        winner.id(),
                        found.getId()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4, 6, 8})
    @DisplayName("BR-60 Farklı öğrencilerin talepleri korunmalı")
    void shouldAllowOneClaimPerStudent(
            int requestCount
    ) throws Exception {

        List<ClaimResult> results = executeRequests(
                requestCount,
                index -> {

                    Long studentId = index % 2 == 0
                            ? claimant.getId()
                            : secondClaimant.getId();

                    return claimService.createClaim(
                            studentId,
                            found.getId(),
                            new ClaimRequest(
                                    DESCRIPTION + " İstek " + index
                            )
                    );
                }
        );

        List<ClaimResult> successes =
                successfulResults(results);

        List<ClaimResult> failures =
                failedResults(results);

        assertThat(successes).hasSize(2);

        assertThat(failures)
                .hasSize(requestCount - 2);

        assertThat(failures).allSatisfy(
                result -> assertThat(result.failure())
                        .isInstanceOf(
                                DuplicateClaimException.class
                        )
        );

        assertThat(successes)
                .extracting(
                        result -> result.response().claimantId()
                )
                .containsExactlyInAnyOrder(
                        claimant.getId(),
                        secondClaimant.getId()
                );

        assertThat(claimCount()).isEqualTo(2L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isEqualTo(2L);

        for (ClaimResult result : successes) {

            ClaimResponse response = result.response();

            Claim saved = claimRepository
                    .findById(response.id())
                    .orElseThrow();

            assertThat(saved.getClaimantId())
                    .isEqualTo(response.claimantId());

            assertThat(saved.getOwnershipDescription())
                    .isEqualTo(response.ownershipDescription());

            verify(auditLogService)
                    .logClaimCreation(
                            response.claimantId(),
                            response.id(),
                            found.getId()
                    );
        }

        verifyNoMoreInteractions(auditLogService);

        assertItemPreserved();
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6, 8})
    @DisplayName("Eş zamanlı iptallerden yalnızca biri başarılı olmalı")
    void shouldPreventConcurrentCancellation(
            int requestCount
    ) throws Exception {

        ClaimResponse created = createClaim();

        clearInvocations(auditLogService);

        List<ClaimResult> results = executeRequests(
                requestCount,
                index -> claimService.cancelClaim(
                        claimant.getId(),
                        created.id(),
                        created.version()
                )
        );

        List<ClaimResult> successes =
                successfulResults(results);

        List<ClaimResult> failures =
                failedResults(results);

        assertThat(successes).hasSize(1);

        assertThat(failures)
                .hasSize(requestCount - 1);

        assertThat(failures).allSatisfy(
                result -> assertThat(result.failure())
                        .isInstanceOf(
                                OptimisticLockingFailureException.class
                        )
        );

        ClaimResponse winner =
                successes.get(0).response();

        assertThat(winner.status())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(winner.version())
                .isEqualTo(created.version() + 1);

        Claim saved = claimRepository
                .findById(created.id())
                .orElseThrow();

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(saved.getVersion())
                .isEqualTo(created.version() + 1);

        assertThat(saved.getCancelledAt()).isNotNull();

        assertThat(saved.getReviewedBy()).isNull();

        assertThat(saved.getRejectionReason()).isNull();

        assertThat(claimCount()).isEqualTo(1L);

        assertItemPreserved();

        verify(auditLogService)
                .logClaimCancellation(
                        claimant.getId(),
                        created.id()
                );

        verifyNoMoreInteractions(auditLogService);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4, 8})
    @DisplayName("Mevcut aktif talep varsa tüm yeni istekler reddedilmeli")
    void shouldRejectAllRequestsWhenClaimExists(
            int requestCount
    ) throws Exception {

        ClaimResponse existing = createClaim();

        clearInvocations(auditLogService);

        List<ClaimResult> results = executeRequests(
                requestCount,
                index -> createClaim()
        );

        assertThat(successfulResults(results)).isEmpty();

        assertThat(failedResults(results))
                .hasSize(requestCount);

        assertThat(results).allSatisfy(
                result -> assertThat(result.failure())
                        .isInstanceOf(
                                DuplicateClaimException.class
                        )
        );

        assertThat(claimCount()).isEqualTo(1L);

        Claim saved = claimRepository
                .findById(existing.id())
                .orElseThrow();

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(saved.getVersion())
                .isEqualTo(existing.version());

        verify(auditLogService, never())
                .logClaimCreation(
                        eq(claimant.getId()),
                        anyLong(),
                        eq(found.getId())
                );

        verifyNoMoreInteractions(auditLogService);

        assertItemPreserved();
    }

    @Test
    @DisplayName("İptal sonrasında eş zamanlı yeniden başvuru korunmalı")
    void shouldAllowOneRetryAfterCancellation()
            throws Exception {

        ClaimResponse original = createClaim();

        cancelClaim(original);

        clearInvocations(auditLogService);

        List<ClaimResult> results = executeRequests(
                4,
                index -> createClaim()
        );

        assertThat(successfulResults(results))
                .hasSize(1);

        assertThat(failedResults(results))
                .hasSize(3);

        assertThat(failedResults(results)).allSatisfy(
                result -> assertThat(result.failure())
                        .isInstanceOf(
                                DuplicateClaimException.class
                        )
        );

        ClaimResponse retry =
                successfulResults(results).get(0).response();

        assertThat(retry.id())
                .isNotEqualTo(original.id());

        assertThat(claimCount()).isEqualTo(2L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.CANCELLED
                )
        ).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isEqualTo(1L);

        verify(auditLogService)
                .logClaimCreation(
                        claimant.getId(),
                        retry.id(),
                        found.getId()
                );

        verifyNoMoreInteractions(auditLogService);

        assertItemPreserved();
    }

    @Test
    @DisplayName("İki öğrencinin eş zamanlı iptalleri korunmalı")
    void shouldAllowIndependentCancellations()
            throws Exception {

        ClaimResponse first = createClaim();

        ClaimResponse second = claimService.createClaim(
                secondClaimant.getId(),
                found.getId(),
                request()
        );

        clearInvocations(auditLogService);

        List<ClaimResult> results = executeRequests(
                2,
                index -> {

                    ClaimResponse current =
                            index == 0 ? first : second;

                    return claimService.cancelClaim(
                            current.claimantId(),
                            current.id(),
                            current.version()
                    );
                }
        );

        assertThat(successfulResults(results))
                .hasSize(2);

        assertThat(failedResults(results)).isEmpty();

        assertThat(claimCount()).isEqualTo(2L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.CANCELLED
                )
        ).isEqualTo(2L);

        verify(auditLogService)
                .logClaimCancellation(
                        first.claimantId(),
                        first.id()
                );

        verify(auditLogService)
                .logClaimCancellation(
                        second.claimantId(),
                        second.id()
                );

        verifyNoMoreInteractions(auditLogService);

        assertItemPreserved();
    }
}