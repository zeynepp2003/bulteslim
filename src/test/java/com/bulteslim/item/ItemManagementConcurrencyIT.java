package com.bulteslim.item;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@DisplayName("İlan yönetimi eş zamanlılık testleri")
class ItemManagementConcurrencyIT
        extends ItemManagementFixture {

    @Autowired
    private PlatformTransactionManager transactionManager;

    private void awaitBarrier(CyclicBarrier barrier) {

        try {

            barrier.await(10, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(exception);

        } catch (BrokenBarrierException | TimeoutException exception) {

            throw new IllegalStateException(exception);
        }
    }

    private boolean executeConcurrentOperation(
            Operation operation,
            CyclicBarrier barrier
    ) {

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.setTimeout(20);

        try {

            transaction.executeWithoutResult(status -> {

                Item item = reloadItem();

                assertThat(item.getVersion())
                        .isEqualTo(version);

                assertThat(item.getStatus())
                        .isEqualTo(ItemStatus.ACTIVE);

                awaitBarrier(barrier);

                executeOperation(operation);
            });

            return true;

        } catch (OptimisticLockingFailureException exception) {

            return false;
        }
    }

    private void verifyWinningOperation(Operation winner) {

        Item saved = reloadItem();

        assertThat(saved.getVersion())
                .isEqualTo(version + 1);

        assertThat(saved.getOwnerId())
                .isEqualTo(studentId);

        switch (winner) {

            case UPDATE -> {

                assertThat(saved.getTitle())
                        .isEqualTo(UPDATED_TITLE);

                assertThat(saved.getDescription())
                        .isEqualTo(updateRequest.description());

                assertThat(saved.getStatus())
                        .isEqualTo(ItemStatus.ACTIVE);

                assertThat(saved.getRemovedBy()).isNull();

                verify(auditLogService).logItemUpdate(
                        studentId,
                        itemId,
                        version,
                        version + 1
                );
            }

            case CLOSE -> {

                assertThat(saved.getStatus())
                        .isEqualTo(ItemStatus.CLOSED);

                assertThat(saved.getTitle())
                        .isEqualTo(ORIGINAL_TITLE);

                assertThat(saved.getRemovedBy()).isNull();

                verify(auditLogService).logItemClosure(
                        studentId,
                        itemId
                );
            }

            case OWNER_REMOVE -> {

                assertThat(saved.getStatus())
                        .isEqualTo(ItemStatus.REMOVED);

                assertThat(saved.getTitle())
                        .isEqualTo(ORIGINAL_TITLE);

                assertThat(saved.getRemovedBy())
                        .isEqualTo(studentId);

                assertThat(saved.getRemovalReason()).isNull();

                assertThat(saved.getRemovedAt()).isNotNull();

                verify(auditLogService).logItemRemoval(
                        studentId,
                        itemId,
                        ItemStatus.ACTIVE,
                        null
                );
            }

            case STAFF_REMOVE -> {

                assertThat(saved.getStatus())
                        .isEqualTo(ItemStatus.REMOVED);

                assertThat(saved.getTitle())
                        .isEqualTo(ORIGINAL_TITLE);

                assertThat(saved.getRemovedBy())
                        .isEqualTo(staffId);

                assertThat(saved.getRemovalReason())
                        .isEqualTo(REASON);

                assertThat(saved.getRemovedAt()).isNotNull();

                verify(auditLogService).logItemRemoval(
                        staffId,
                        itemId,
                        ItemStatus.ACTIVE,
                        REASON
                );
            }
        }

        verifyNoMoreInteractions(auditLogService);
    }

    @ParameterizedTest
    @CsvSource({
        "UPDATE, UPDATE",
        "UPDATE, CLOSE",
        "UPDATE, OWNER_REMOVE",
        "UPDATE, STAFF_REMOVE",
        "CLOSE, CLOSE",
        "CLOSE, OWNER_REMOVE",
        "CLOSE, STAFF_REMOVE",
        "OWNER_REMOVE, OWNER_REMOVE",
        "OWNER_REMOVE, STAFF_REMOVE",
        "STAFF_REMOVE, STAFF_REMOVE"
    })
    @DisplayName("Aynı sürümde yalnızca bir işlem başarılı olmalı")
    void shouldAllowOnlyOneConcurrentOperation(
            Operation first,
            Operation second
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CyclicBarrier barrier = new CyclicBarrier(2);

        try {

            Future<Boolean> firstResult = executor.submit(
                    () -> executeConcurrentOperation(
                            first,
                            barrier
                    )
            );

            Future<Boolean> secondResult = executor.submit(
                    () -> executeConcurrentOperation(
                            second,
                            barrier
                    )
            );

            boolean firstSucceeded = firstResult.get(
                    30,
                    TimeUnit.SECONDS
            );

            boolean secondSucceeded = secondResult.get(
                    30,
                    TimeUnit.SECONDS
            );

            assertThat(firstSucceeded)
                    .isNotEqualTo(secondSucceeded);

            Operation winner = firstSucceeded
                    ? first
                    : second;

            verifyWinningOperation(winner);

        } finally {

            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();
        }
    }
}