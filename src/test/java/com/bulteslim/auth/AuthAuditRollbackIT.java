package com.bulteslim.auth;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditLogRepository;
import com.bulteslim.audit.AuditLogService;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Kullanıcı kaydı denetim hatası rollback testleri")
class AuthAuditRollbackIT {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @MockitoBean
    private AuditLogService auditLogService;

    private RegisterRequest createRequest() {

        return new RegisterRequest(
                "Zeynep",
                "Demir",
                "rollback@example.com",
                "Test1234"
        );
    }

    @Test
    @DisplayName("Denetim hatasında kullanıcı kaydı geri alınmalı")
    void shouldRollbackUserWhenAuditFails() {

        long usersBefore = userRepository.count();

        long logsBefore = auditLogRepository.count();

        AtomicReference<Long> insertedId =
                new AtomicReference<>();

        doAnswer(invocation -> {

            Long userId = invocation.getArgument(0);

            insertedId.set(userId);

            assertThat(userRepository.existsById(userId))
                    .isTrue();

            throw new IllegalStateException(
                    "Denetim servisi hatası"
            );

        }).when(auditLogService)
                .logUserRegistration(anyLong());

        assertThatThrownBy(
                () -> authService.register(createRequest())
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Denetim servisi hatası");

        assertThat(insertedId.get()).isNotNull();

        assertThat(
                userRepository.existsById(insertedId.get())
        ).isFalse();

        assertThat(userRepository.existsByEmail(
                "rollback@example.com"
        )).isFalse();

        assertThat(userRepository.count())
                .isEqualTo(usersBefore);

        assertThat(auditLogRepository.count())
                .isEqualTo(logsBefore);

        verify(auditLogService)
                .logUserRegistration(insertedId.get());
    }

    @Test
    @DisplayName("Denetim veri bütünlüğü hatası kayıt işlemini geri almalı")
    void shouldRollbackOnAuditIntegrityFailure() {

        long before = userRepository.count();

        doAnswer(invocation -> {

            throw new DataIntegrityViolationException(
                    "Audit persistence error"
            );

        }).when(auditLogService)
                .logUserRegistration(anyLong());

        assertThatThrownBy(
                () -> authService.register(createRequest())
        )
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("Audit persistence error");

        assertThat(userRepository.count())
                .isEqualTo(before);

        assertThat(userRepository.existsByEmail(
                "rollback@example.com"
        )).isFalse();
    }
}