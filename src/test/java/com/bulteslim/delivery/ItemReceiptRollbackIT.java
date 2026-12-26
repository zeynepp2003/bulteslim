package com.bulteslim.delivery;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;

@DisplayName("Teslim alma transaction geri alma testleri")
class ItemReceiptRollbackIT extends ItemReceiptFixture {

    @MockitoBean
    private AuditLogService auditLogService;

    @AfterEach
    void cleanUp() {

        cleanReceiptData();
    }

    private Map<String, Object> readItemRow() {

        return jdbc.queryForMap(
                "SELECT * FROM items WHERE id = ?",
                found.getId()
        );
    }

    private void assertRollback(
            ItemReceiptRequest receiptRequest,
            RuntimeException failure
    ) {

        Map<String, Object> before = readItemRow();

        long previousVersion = found.getVersion();

        AtomicReference<Long> receiptId =
                new AtomicReference<>();

        doAnswer(invocation -> {

            ItemReceipt receipt = receiptRepository
                    .findByItemId(found.getId())
                    .orElseThrow();

            receiptId.set(receipt.getId());

            String currentStatus = jdbc.queryForObject(
                    """
                    SELECT status
                    FROM items
                    WHERE id = ?
                    """,
                    String.class,
                    found.getId()
            );

            assertThat(currentStatus)
                    .isEqualTo("RECEIVED");

            assertThat(
                    receiptRepository.countByItemId(
                            found.getId()
                    )
            ).isEqualTo(1);

            throw failure;

        }).when(auditLogService)
                .logItemReceipt(
                        staff.getId(),
                        found.getId()
                );

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        found.getId(),
                        receiptRequest
                )
        ).isSameAs(failure);

        assertThat(receiptId.get()).isNotNull();

        assertThat(
                receiptRepository.findById(receiptId.get())
        ).isEmpty();

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isZero();

        assertThat(
                receiptAuditCount(found.getId())
        ).isZero();

        Item reloaded = itemRepository
                .findById(found.getId())
                .orElseThrow();

        assertThat(reloaded.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertThat(reloaded.getVersion())
                .isEqualTo(previousVersion);

        assertThat(readItemRow()).isEqualTo(before);

        verify(auditLogService).logItemReceipt(
                staff.getId(),
                found.getId()
        );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("Denetim servisi hatasında teslim alma geri alınmalı")
    void shouldRollbackOnAuditFailure() {

        assertRollback(
                request,
                new IllegalStateException(
                        "Denetim servisi hatası"
                )
        );
    }

    @Test
    @DisplayName("Denetim veri bütünlüğü hatasında işlem geri alınmalı")
    void shouldRollbackOnAuditIntegrityFailure() {

        assertRollback(
                request,
                new DataIntegrityViolationException(
                        "Denetim kaydı oluşturulamadı."
                )
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        " ",
        "Eşya teslim alındı.",
        "Çanta üçüncü dolaba yerleştirildi."
    })
    @DisplayName("Farklı not içeriklerinde rollback korunmalı")
    void shouldRollbackWithDifferentNotes(String notes) {

        assertRollback(
                new ItemReceiptRequest(notes),
                new IllegalStateException(
                        "İşlem geri alındı."
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 499, 500})
    @DisplayName("Sınır uzunluklarındaki notlarla rollback çalışmalı")
    void shouldRollbackWithBoundaryNotes(int length) {

        assertRollback(
                new ItemReceiptRequest(
                        "A".repeat(length)
                ),
                new IllegalStateException(
                        "Denetim işlemi başarısız."
                )
        );
    }

    @Test
    @DisplayName("Rollback diğer ilanların durumunu değiştirmemeli")
    void shouldPreserveOtherItemsAfterRollback() {

        Map<String, Object> before = jdbc.queryForMap(
                "SELECT * FROM items WHERE id = ?",
                lost.getId()
        );

        assertRollback(
                request,
                new IllegalStateException(
                        "Denetim işlemi başarısız."
                )
        );

        Map<String, Object> after = jdbc.queryForMap(
                "SELECT * FROM items WHERE id = ?",
                lost.getId()
        );

        assertThat(after).isEqualTo(before);

        assertThat(
                receiptRepository.countByItemId(lost.getId())
        ).isZero();
    }
}