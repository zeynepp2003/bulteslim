package com.bulteslim.item;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.mockito.stubbing.Answer;
import org.springframework.dao.DataIntegrityViolationException;

@DisplayName("İlan yönetimi transaction geri alma testleri")
class ItemManagementRollbackIT
        extends ItemManagementFixture {

    private Map<String, Object> readDatabaseRow() {

        return jdbcTemplate.queryForMap(
                "SELECT * FROM items WHERE id = ?",
                itemId
        );
    }

    private void prepareAuditFailure(
            Operation operation,
            RuntimeException exception
    ) {

        Answer<Void> failure = invocation -> {

            Long currentVersion = jdbcTemplate.queryForObject(
                    "SELECT version FROM items WHERE id = ?",
                    Long.class,
                    itemId
            );

            assertThat(currentVersion)
                    .isEqualTo(version + 1);

            throw exception;
        };

        switch (operation) {

            case UPDATE -> doAnswer(failure)
                    .when(auditLogService)
                    .logItemUpdate(
                            studentId,
                            itemId,
                            version,
                            version + 1
                    );

            case CLOSE -> doAnswer(failure)
                    .when(auditLogService)
                    .logItemClosure(
                            studentId,
                            itemId
                    );

            case OWNER_REMOVE -> doAnswer(failure)
                    .when(auditLogService)
                    .logItemRemoval(
                            studentId,
                            itemId,
                            ItemStatus.ACTIVE,
                            null
                    );

            case STAFF_REMOVE -> doAnswer(failure)
                    .when(auditLogService)
                    .logItemRemoval(
                            staffId,
                            itemId,
                            ItemStatus.ACTIVE,
                            REASON
                    );
        }
    }

    private void verifyAuditAttempt(Operation operation) {

        switch (operation) {

            case UPDATE -> verify(auditLogService)
                    .logItemUpdate(
                            studentId,
                            itemId,
                            version,
                            version + 1
                    );

            case CLOSE -> verify(auditLogService)
                    .logItemClosure(
                            studentId,
                            itemId
                    );

            case OWNER_REMOVE -> verify(auditLogService)
                    .logItemRemoval(
                            studentId,
                            itemId,
                            ItemStatus.ACTIVE,
                            null
                    );

            case STAFF_REMOVE -> verify(auditLogService)
                    .logItemRemoval(
                            staffId,
                            itemId,
                            ItemStatus.ACTIVE,
                            REASON
                    );
        }

        verifyNoMoreInteractions(auditLogService);
    }

    private void assertRollback(
            Operation operation,
            RuntimeException failure
    ) {

        Map<String, Object> before = readDatabaseRow();

        prepareAuditFailure(operation, failure);

        assertThatThrownBy(
                () -> executeOperation(operation)
        ).isSameAs(failure);

        verifyAuditAttempt(operation);

        Map<String, Object> after = readDatabaseRow();

        assertThat(after).isEqualTo(before);

        Item item = reloadItem();

        assertThat(item.getVersion()).isEqualTo(version);
        assertThat(item.getStatus()).isEqualTo(ItemStatus.ACTIVE);
        assertThat(item.getTitle()).isEqualTo(ORIGINAL_TITLE);
        assertThat(item.getOwnerId()).isEqualTo(studentId);
        assertThat(item.getRemovedBy()).isNull();
        assertThat(item.getRemovedAt()).isNull();
        assertThat(item.getRemovalReason()).isNull();
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Denetim servisi hatasında işlem geri alınmalı")
    void shouldRollbackOnAuditFailure(Operation operation) {

        assertRollback(
                operation,
                new IllegalStateException(
                        "Denetim servisi hatası"
                )
        );
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Veri bütünlüğü hatasında işlem geri alınmalı")
    void shouldRollbackOnIntegrityFailure(Operation operation) {

        assertRollback(
                operation,
                new DataIntegrityViolationException(
                        "Denetim kaydı oluşturulamadı"
                )
        );
    }
}