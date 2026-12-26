package com.bulteslim.delivery;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;

@DisplayName("BR-52 Teslim alma eş zamanlılık testleri")
class ItemReceiptConcurrencyIT extends ItemReceiptFixture {

    @MockitoBean
    private AuditLogService auditLogService;

    private record ReceiptResult(
            boolean successful,
            Long staffId,
            Long receiptId,
            String notes
    ) {
    }

    @AfterEach
    void cleanUp() {

        cleanReceiptData();
    }

    private ReceiptResult receiveConcurrently(
            Long staffId,
            String notes,
            CyclicBarrier barrier
    ) throws Exception {

        barrier.await(15, TimeUnit.SECONDS);

        try {

            ItemReceiptResponse response =
                    receiptService.receiveItem(
                            staffId,
                            found.getId(),
                            new ItemReceiptRequest(notes)
                    );

            return new ReceiptResult(
                    true,
                    staffId,
                    response.id(),
                    notes
            );

        } catch (InvalidItemStateException exception) {

            return new ReceiptResult(
                    false,
                    staffId,
                    null,
                    notes
            );
        }
    }

    private List<ReceiptResult> executeRequests(
            List<Long> staffIds
    ) throws Exception {

        int count = staffIds.size();

        ExecutorService executor =
                Executors.newFixedThreadPool(count);

        CyclicBarrier barrier = new CyclicBarrier(count);

        List<Future<ReceiptResult>> futures =
                new ArrayList<>();

        try {

            for (int index = 0; index < count; index++) {

                Long staffId = staffIds.get(index);

                String notes = "Teslim alma işlemi " + index;

                futures.add(
                        executor.submit(
                                () -> receiveConcurrently(
                                        staffId,
                                        notes,
                                        barrier
                                )
                        )
                );
            }

            List<ReceiptResult> results = new ArrayList<>();

            for (Future<ReceiptResult> future : futures) {

                results.add(
                        future.get(30, TimeUnit.SECONDS)
                );
            }

            return results;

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

    private void verifySingleSuccessfulReceipt(
            List<ReceiptResult> results
    ) {

        List<ReceiptResult> successful = results.stream()
                .filter(ReceiptResult::successful)
                .toList();

        assertThat(successful).hasSize(1);

        long rejected = results.stream()
                .filter(result -> !result.successful())
                .count();

        assertThat(rejected)
                .isEqualTo(results.size() - 1L);

        ReceiptResult winner = successful.get(0);

        assertThat(winner.receiptId()).isPositive();

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);

        ItemReceipt saved = receiptRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getId())
                .isEqualTo(winner.receiptId());

        assertThat(saved.getReceivedBy())
                .isEqualTo(winner.staffId());

        assertThat(saved.getNotes())
                .isEqualTo(winner.notes());

        assertThat(saved.getReceivedAt()).isNotNull();

        assertThat(saved.getCreatedAt()).isNotNull();

        Item reloaded = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(reloaded.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(reloaded.getVersion())
                .isEqualTo(found.getVersion() + 1);

        assertThat(reloaded.getOwnerId())
                .isEqualTo(student.getId());

        verify(auditLogService).logItemReceipt(
                winner.staffId(),
                found.getId()
        );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("İki farklı görevlinin yalnızca biri teslim alabilmeli")
    void shouldAllowOnlyOneOfTwoStaffMembers()
            throws Exception {

        List<ReceiptResult> results = executeRequests(
                List.of(
                        staff.getId(),
                        otherStaff.getId()
                )
        );

        verifySingleSuccessfulReceipt(results);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 8})
    @DisplayName("Aynı görevlinin eş zamanlı istekleri tekrarlanmamalı")
    void shouldPreventConcurrentDuplicateRequests(
            int count
    ) throws Exception {

        List<Long> staffIds = new ArrayList<>();

        for (int index = 0; index < count; index++) {

            staffIds.add(staff.getId());
        }

        List<ReceiptResult> results =
                executeRequests(staffIds);

        verifySingleSuccessfulReceipt(results);
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4, 5, 6, 8})
    @DisplayName("Farklı görevlilerin eş zamanlı istekleri korunmalı")
    void shouldPreventConcurrentReceiptsByDifferentStaff(
            int count
    ) throws Exception {

        List<Long> staffIds = new ArrayList<>();

        for (int index = 0; index < count; index++) {

            Long actorId = index % 2 == 0
                    ? staff.getId()
                    : otherStaff.getId();

            staffIds.add(actorId);
        }

        List<ReceiptResult> results =
                executeRequests(staffIds);

        verifySingleSuccessfulReceipt(results);
    }

    @Test
    @DisplayName("Eş zamanlı teslim alma diğer ilanı etkilememeli")
    void shouldPreserveOtherItems() throws Exception {

        List<ReceiptResult> results = executeRequests(
                List.of(
                        staff.getId(),
                        otherStaff.getId(),
                        staff.getId()
                )
        );

        verifySingleSuccessfulReceipt(results);

        Item other = itemRepository
                .findById(lost.getId())
                .orElseThrow();

        assertThat(other.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertThat(other.getVersion())
                .isEqualTo(lost.getVersion());

        assertThat(
                receiptRepository.countByItemId(lost.getId())
        ).isZero();
    }

    @Test
    @DisplayName("Önceden teslim alınmış eşyada tüm istekler reddedilmeli")
    void shouldRejectAllRequestsForReceivedItem()
            throws Exception {

        ItemReceiptResponse original = receive();

        List<ReceiptResult> results = executeRequests(
                List.of(
                        staff.getId(),
                        otherStaff.getId(),
                        staff.getId(),
                        otherStaff.getId()
                )
        );

        assertThat(results)
                .noneMatch(ReceiptResult::successful);

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);

        ItemReceipt saved = receiptRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getId())
                .isEqualTo(original.id());

        assertThat(saved.getReceivedBy())
                .isEqualTo(staff.getId());

        assertThat(saved.getNotes())
                .isEqualTo(original.notes());

        verify(auditLogService).logItemReceipt(
                staff.getId(),
                found.getId()
        );

        verifyNoMoreInteractions(auditLogService);
    }
}