package com.bulteslim.delivery;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.item.ItemStatus;

@DisplayName("Fiziksel teslim eş zamanlılık testleri")
class DeliveryConcurrencyIT extends DeliveryFixture {

    @MockitoBean
    private AuditLogService audit;

    private long itemVersion;

    private long claimVersion;

    @BeforeEach
    void prepareConcurrency() {

        clearInvocations(audit);

        itemVersion = currentItem().getVersion();

        claimVersion = currentClaim().getVersion();
    }

    @AfterEach
    void cleanup() {

        cleanDeliveryData();
    }

    private record Attempt(
            Long staffId,
            DeliveryResponse response,
            RuntimeException failure
    ) {
    }

    private List<Attempt> executeConcurrent(
            int workers,
            boolean differentStaff
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(workers);

        CountDownLatch ready =
                new CountDownLatch(workers);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Attempt>> futures =
                new ArrayList<>();

        Long claimId = approvedClaim.getId();

        Long firstStaff = staff.getId();

        Long secondStaff = otherStaff.getId();

        long expectedVersion = claimVersion;

        try {

            for (int i = 0; i < workers; i++) {

                Long actor = differentStaff && i % 2 != 0
                        ? secondStaff
                        : firstStaff;

                int index = i;

                futures.add(executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(15, TimeUnit.SECONDS)) {

                        throw new IllegalStateException(
                                "Başlangıç zaman aşımı"
                        );
                    }

                    try {

                        DeliveryResponse response =
                                deliveryService.deliver(
                                        actor,
                                        claimId,
                                        expectedVersion,
                                        new DeliveryRequest(
                                                true,
                                                "Teslim işlemi " + index
                                        )
                                );

                        return new Attempt(
                                actor,
                                response,
                                null
                        );

                    } catch (RuntimeException exception) {

                        return new Attempt(
                                actor,
                                null,
                                exception
                        );
                    }
                }));
            }

            assertThat(ready.await(
                    15,
                    TimeUnit.SECONDS
            )).isTrue();

            start.countDown();

            List<Attempt> results = new ArrayList<>();

            for (Future<Attempt> future : futures) {

                results.add(
                        future.get(30, TimeUnit.SECONDS)
                );
            }

            return results;

        } finally {

            start.countDown();

            executor.shutdownNow();

            assertThat(executor.awaitTermination(
                    15,
                    TimeUnit.SECONDS
            )).isTrue();
        }
    }

    private Attempt assertSingleWinner(
            List<Attempt> results
    ) {

        List<Attempt> successful = results.stream()
                .filter(result -> result.response() != null)
                .toList();

        List<Attempt> failed = results.stream()
                .filter(result -> result.failure() != null)
                .toList();

        assertThat(successful).hasSize(1);

        assertThat(failed).hasSize(results.size() - 1);

        for (Attempt attempt : failed) {

            assertThat(attempt.failure())
                    .isInstanceOf(
                            OptimisticLockingFailureException.class
                    );
        }

        Attempt winner = successful.get(0);

        assertThat(winner.response().id()).isPositive();

        assertThat(winner.response().deliveredBy())
                .isEqualTo(winner.staffId());

        return winner;
    }

    private void assertFinalState() {

        assertThat(deliveryCount()).isEqualTo(1L);

        assertThat(deliveryRepository.countByClaimId(
                approvedClaim.getId()
        )).isEqualTo(1L);

        assertThat(deliveryRepository.countByRecipientId(
                recipient.getId()
        )).isEqualTo(1L);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);

        assertThat(currentItem().getVersion())
                .isEqualTo(itemVersion + 1);

        assertThat(currentClaim().getVersion())
                .isEqualTo(claimVersion + 1);

        assertThat(receiptRepository.existsByItemId(
                found.getId()
        )).isTrue();

        verify(audit, times(1)).logClaimCompletion(
                anyLong(),
                anyLong()
        );

        verify(audit, times(1)).logItemDelivery(
                anyLong(),
                anyLong()
        );

        verify(audit, times(1)).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 5, 8})
    @DisplayName("Aynı görevlinin eş zamanlı isteklerinden biri başarılı olmalı")
    void shouldAllowOneDeliveryForSameStaff(int workers)
            throws Exception {

        List<Attempt> results = executeConcurrent(
                workers,
                false
        );

        assertThat(results).hasSize(workers);

        Attempt winner = assertSingleWinner(results);

        assertThat(winner.staffId())
                .isEqualTo(staff.getId());

        assertFinalState();
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 5, 8})
    @DisplayName("Farklı görevlilerden yalnızca biri teslim yapabilmeli")
    void shouldAllowOneDeliveryForDifferentStaff(int workers)
            throws Exception {

        List<Attempt> results = executeConcurrent(
                workers,
                true
        );

        assertThat(results).hasSize(workers);

        Attempt winner = assertSingleWinner(results);

        assertThat(winner.staffId())
                .isIn(staff.getId(), otherStaff.getId());

        assertFinalState();
    }

    @Test
    @DisplayName("Kazanan görevlinin bilgileri saklanmalı")
    void shouldPersistWinningStaff() throws Exception {

        Attempt winner = assertSingleWinner(
                executeConcurrent(2, true)
        );

        Delivery saved = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getId())
                .isEqualTo(winner.response().id());

        assertThat(saved.getDeliveredBy())
                .isEqualTo(winner.staffId());

        assertThat(saved.getRecipientId())
                .isEqualTo(recipient.getId());

        assertThat(saved.getClaimId())
                .isEqualTo(approvedClaim.getId());

        assertFinalState();
    }

    @Test
    @DisplayName("Kaybeden işlemler teslim notunu değiştirememeli")
    void shouldPreserveWinningNotes() throws Exception {

        Attempt winner = assertSingleWinner(
                executeConcurrent(5, true)
        );

        Delivery saved = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getNotes())
                .isEqualTo(winner.response().notes());

        assertFinalState();
    }

    @Test
    @DisplayName("Eş zamanlı teslim kişisel geçmişe tek kayıt eklemeli")
    void shouldCreateOnePersonalHistoryRecord()
            throws Exception {

        Attempt winner = assertSingleWinner(
                executeConcurrent(4, true)
        );

        DeliveryPageResponse history =
                deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        20
                );

        assertThat(history.totalElements()).isEqualTo(1L);

        assertThat(history.content()).hasSize(1);

        assertThat(history.content().get(0).id())
                .isEqualTo(winner.response().id());

        assertFinalState();
    }

    @Test
    @DisplayName("Eş zamanlı teslim bekleyen listeyi bir kez azaltmalı")
    void shouldRemoveOnePendingDelivery()
            throws Exception {

        long before = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertSingleWinner(
                executeConcurrent(4, true)
        );

        long after = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertThat(after).isEqualTo(before - 1);

        assertFinalState();
    }

    @Test
    @DisplayName("Denetim kayıtları kazanan görevliye ait olmalı")
    void shouldAuditWinningStaff() throws Exception {

        Attempt winner = assertSingleWinner(
                executeConcurrent(4, true)
        );

        verify(audit).logClaimCompletion(
                winner.staffId(),
                approvedClaim.getId()
        );

        verify(audit).logItemDelivery(
                winner.staffId(),
                found.getId()
        );

        verify(audit).logDeliveryCompletion(
                winner.staffId(),
                winner.response().id(),
                found.getId(),
                approvedClaim.getId(),
                recipient.getId()
        );

        assertFinalState();
    }
}