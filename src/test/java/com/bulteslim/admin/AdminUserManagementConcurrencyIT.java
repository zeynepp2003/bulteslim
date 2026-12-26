package com.bulteslim.admin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditLogService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Yönetici eş zamanlı işlem entegrasyon testleri")
class AdminUserManagementConcurrencyIT {

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private AdminUserManagementService service;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private AuditLogService auditLogService;

    private AppUser firstAdmin;

    private AppUser secondAdmin;

    private AppUser student;

    private ExecutorService executor;

    private CyclicBarrier barrier;

    private enum Operation {
        CHANGE_ROLE,
        DEACTIVATE
    }

    private record OperationResult(
            Long adminId,
            Operation operation,
            boolean successful
    ) {
    }

    @BeforeEach
    void setUp() {

        firstAdmin = createUser(Role.ADMIN);

        secondAdmin = createUser(Role.ADMIN);

        student = createUser(Role.STUDENT);

        executor = Executors.newFixedThreadPool(2);

        barrier = new CyclicBarrier(2);
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    @AfterEach
    void cleanUp() throws InterruptedException {

        if (executor != null) {

            executor.shutdownNow();

            if (!executor.awaitTermination(
                    15,
                    TimeUnit.SECONDS
            )) {
                throw new IllegalStateException(
                        "Test işlemleri sonlandırılamadı."
                );
            }
        }

        if (student != null) {
            userRepository.deleteById(student.getId());
        }

        if (firstAdmin != null) {
            userRepository.deleteById(firstAdmin.getId());
        }

        if (secondAdmin != null) {
            userRepository.deleteById(secondAdmin.getId());
        }
    }

    private void waitForBothTransactions() {

        try {

            barrier.await(10, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(exception);

        } catch (BrokenBarrierException
                | TimeoutException exception) {

            throw new IllegalStateException(exception);
        }
    }

    private OperationResult executeOperation(
            Long adminId,
            Operation operation
    ) {

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.setTimeout(20);

        try {

            transaction.executeWithoutResult(status -> {

                AppUser target = userRepository
                        .findById(student.getId())
                        .orElseThrow();

                long version = target.getVersion();

                assertThat(version)
                        .isEqualTo(student.getVersion());

                waitForBothTransactions();

                if (operation == Operation.CHANGE_ROLE) {

                    service.changeRole(
                            adminId,
                            target.getId(),
                            version,
                            new ChangeRoleRequest(Role.STAFF)
                    );

                } else {

                    service.changeStatus(
                            adminId,
                            target.getId(),
                            version,
                            new ChangeStatusRequest(false)
                    );
                }
            });

            return new OperationResult(
                    adminId,
                    operation,
                    true
            );

        } catch (OptimisticLockingFailureException exception) {

            return new OperationResult(
                    adminId,
                    operation,
                    false
            );
        }
    }

    private List<OperationResult> runConcurrently(
            Operation firstOperation,
            Operation secondOperation
    ) throws Exception {

        Future<OperationResult> first = executor.submit(
                () -> executeOperation(
                        firstAdmin.getId(),
                        firstOperation
                )
        );

        Future<OperationResult> second = executor.submit(
                () -> executeOperation(
                        secondAdmin.getId(),
                        secondOperation
                )
        );

        return List.of(
                first.get(30, TimeUnit.SECONDS),
                second.get(30, TimeUnit.SECONDS)
        );
    }

    private OperationResult assertSingleWinner(
            List<OperationResult> results
    ) {

        List<OperationResult> successful = results.stream()
                .filter(OperationResult::successful)
                .toList();

        assertThat(successful).hasSize(1);

        assertThat(results)
                .filteredOn(result -> !result.successful())
                .hasSize(1);

        return successful.get(0);
    }

    private AppUser reloadStudent() {

        return userRepository.findById(student.getId())
                .orElseThrow();
    }

    @Test
    @DisplayName("BR-88 İki rol güncellemesinden biri başarılı olmalı")
    void shouldAllowOnlyOneConcurrentRoleChange()
            throws Exception {

        List<OperationResult> results = runConcurrently(
                Operation.CHANGE_ROLE,
                Operation.CHANGE_ROLE
        );

        OperationResult winner = assertSingleWinner(results);

        AppUser updated = reloadStudent();

        assertThat(updated.getRole()).isEqualTo(Role.STAFF);

        assertThat(updated.getVersion())
                .isEqualTo(student.getVersion() + 1);

        assertThat(updated.isActive()).isTrue();

        verify(auditLogService).logRoleChange(
                winner.adminId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("BR-88 İki pasifleştirmeden biri başarılı olmalı")
    void shouldAllowOnlyOneConcurrentDeactivation()
            throws Exception {

        List<OperationResult> results = runConcurrently(
                Operation.DEACTIVATE,
                Operation.DEACTIVATE
        );

        OperationResult winner = assertSingleWinner(results);

        AppUser updated = reloadStudent();

        assertThat(updated.isActive()).isFalse();

        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);

        assertThat(updated.getVersion())
                .isEqualTo(student.getVersion() + 1);

        verify(auditLogService).logAccountStatusChange(
                winner.adminId(),
                student.getId(),
                true,
                false
        );

        verifyNoMoreInteractions(auditLogService);
    }

    @Test
    @DisplayName("Eş zamanlı rol ve durum işlemleri çakışmalı")
    void shouldPreventConcurrentRoleAndStatusUpdates()
            throws Exception {

        List<OperationResult> results = runConcurrently(
                Operation.CHANGE_ROLE,
                Operation.DEACTIVATE
        );

        OperationResult winner = assertSingleWinner(results);

        AppUser updated = reloadStudent();

        assertThat(updated.getVersion())
                .isEqualTo(student.getVersion() + 1);

        if (winner.operation() == Operation.CHANGE_ROLE) {

            assertThat(updated.getRole())
                    .isEqualTo(Role.STAFF);

            assertThat(updated.isActive()).isTrue();

            verify(auditLogService).logRoleChange(
                    winner.adminId(),
                    student.getId(),
                    Role.STUDENT,
                    Role.STAFF
            );

        } else {

            assertThat(updated.getRole())
                    .isEqualTo(Role.STUDENT);

            assertThat(updated.isActive()).isFalse();

            verify(auditLogService).logAccountStatusChange(
                    winner.adminId(),
                    student.getId(),
                    true,
                    false
            );
        }

        verifyNoMoreInteractions(auditLogService);
    }
}