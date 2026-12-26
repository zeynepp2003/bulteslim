package com.bulteslim.auth;

import static org.assertj.core.api.Assertions.assertThat;
import org.hibernate.exception.ConstraintViolationException;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bulteslim.exception.EmailAlreadyExistsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kullanıcı kayıt servisi birim testleri")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest request;

    @BeforeEach
    void setUp() {

        request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );
    }

    private void prepareSuccessfulRegistration() {

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        when(userRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("FR-01 Geçerli bilgilerle kayıt oluşturulmalı")
    void shouldRegisterUserSuccessfully() {

        prepareSuccessfulRegistration();

        UserResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.firstName()).isEqualTo("Ayşe");
        assertThat(response.lastName()).isEqualTo("Yılmaz");
        assertThat(response.email())
                .isEqualTo("student@example.com");

        verify(userRepository).saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("FR-02 Kayıtlı e-posta reddedilmeli")
    void shouldRejectDuplicateEmail() {

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(true);

        EmailAlreadyExistsException exception = assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(request)
        );

        assertThat(exception.getMessage())
                .isEqualTo("Bu e-posta adresi zaten kayıtlı.");

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("FR-03 Yeni kullanıcı STUDENT rolü almalı")
    void shouldAssignStudentRole() {

        prepareSuccessfulRegistration();

        UserResponse response = authService.register(request);

        assertThat(response.role()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("BR-07 Yeni kullanıcı aktif olmalı")
    void shouldCreateActiveUser() {

        prepareSuccessfulRegistration();

        UserResponse response = authService.register(request);

        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("NFR-01 Parola özetleme işlemi yapılmalı")
    void shouldEncodePassword() {

        prepareSuccessfulRegistration();

        authService.register(request);

        verify(passwordEncoder, times(1))
                .encode(request.password());
    }

    @Test
    @DisplayName("Kullanıcı yalnızca bir kez kaydedilmeli")
    void shouldSaveUserOnlyOnce() {

        prepareSuccessfulRegistration();

        authService.register(request);

        verify(userRepository, times(1))
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("BR-04 E-posta benzersizliği kontrol edilmeli")
    void shouldCheckEmailBeforeRegistration() {

        prepareSuccessfulRegistration();

        authService.register(request);

        verify(userRepository, times(1))
                .existsByEmail("student@example.com");
    }

    @Test
    @DisplayName("Normalize edilmiş kullanıcı bilgileri kaydedilmeli")
    void shouldSaveNormalizedUserInformation() {

        RegisterRequest input = new RegisterRequest(
                "  Ayşe  ",
                "  Yılmaz  ",
                "  STUDENT@EXAMPLE.COM  ",
                "Test1234"
        );

        prepareSuccessfulRegistration();

        authService.register(input);

        ArgumentCaptor<AppUser> captor =
                ArgumentCaptor.forClass(AppUser.class);

        verify(userRepository).saveAndFlush(captor.capture());

        AppUser savedUser = captor.getValue();

        assertThat(savedUser.getFirstName()).isEqualTo("Ayşe");
        assertThat(savedUser.getLastName()).isEqualTo("Yılmaz");
        assertThat(savedUser.getEmail())
                .isEqualTo("student@example.com");
    }

    @Test
    @DisplayName("Parola özetleme başarısızsa kayıt yapılmamalı")
    void shouldNotSaveWhenPasswordEncodingFails() {

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenThrow(new IllegalStateException(
                        "Parola özetleme hatası"
                ));

        assertThrows(
                IllegalStateException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("Eş zamanlı mükerrer kayıt hatası yönetilmeli")
    void shouldHandleDuplicateEmailConstraintViolation() {

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        ConstraintViolationException cause =
                mock(ConstraintViolationException.class);

        when(cause.getConstraintName())
                .thenReturn("uk_users_email");

        when(userRepository.saveAndFlush(any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Benzersizlik hatası",
                        cause
                ));

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(request)
        );
    }

    @Test
    @DisplayName("Diğer veritabanı hataları korunmalı")
    void shouldPropagateOtherDatabaseErrors() {

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encoded-password");

        DataIntegrityViolationException databaseError =
                new DataIntegrityViolationException(
                        "Veritabanı hatası"
                );

        when(userRepository.saveAndFlush(any(AppUser.class)))
                .thenThrow(databaseError);

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> authService.register(request)
        );

        assertThat(exception).isSameAs(databaseError);
    }
}