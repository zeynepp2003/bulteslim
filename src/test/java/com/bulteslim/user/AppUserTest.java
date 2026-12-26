package com.bulteslim.user;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Kullanıcı birim testleri")
class AppUserTest {

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = new AppUser(
                "Zeynep",
                "Mecni",
                "student@example.com",
                "encoded-password"
        );
    }

    @Test
    @DisplayName("Yeni kullanıcı öğrenci rolüyle oluşturulmalı")
    void shouldAssignStudentRoleByDefault() {
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("Yeni kullanıcı aktif olmalı")
    void shouldBeActiveByDefault() {
        assertThat(user.isActive()).isTrue();
    }

    @Test
    @DisplayName("Kullanıcı bilgileri doğru oluşturulmalı")
    void shouldCreateUserWithCorrectValues() {
        assertThat(user.getFirstName()).isEqualTo("Zeynep");
        assertThat(user.getLastName()).isEqualTo("Mecni");
        assertThat(user.getEmail()).isEqualTo("student@example.com");
        assertThat(user.getPasswordHash())
                .isEqualTo("encoded-password");
    }

    @Test
    @DisplayName("Ad ve soyad çevresindeki boşluklar temizlenmeli")
    void shouldTrimFirstNameAndLastName() {
        AppUser newUser = new AppUser(
                "  Ayşe  ",
                "  Yılmaz  ",
                "ayse@example.com",
                "encoded-password"
        );

        assertThat(newUser.getFirstName()).isEqualTo("Ayşe");
        assertThat(newUser.getLastName()).isEqualTo("Yılmaz");
    }

    @Test
    @DisplayName("E-posta küçük harfe dönüştürülmeli")
    void shouldNormalizeEmailToLowerCase() {
        AppUser newUser = new AppUser(
                "Ali",
                "Kaya",
                "ALI@EXAMPLE.COM",
                "encoded-password"
        );

        assertThat(newUser.getEmail())
                .isEqualTo("ali@example.com");
    }

    @Test
    @DisplayName("E-posta çevresindeki boşluklar temizlenmeli")
    void shouldTrimEmail() {
        AppUser newUser = new AppUser(
                "Ali",
                "Kaya",
                "  ali@example.com  ",
                "encoded-password"
        );

        assertThat(newUser.getEmail())
                .isEqualTo("ali@example.com");
    }

    @Test
    @DisplayName("Profil bilgileri güncellenebilmeli")
    void shouldUpdateProfile() {
        user.updateProfile("Elif", "Demir");

        assertThat(user.getFirstName()).isEqualTo("Elif");
        assertThat(user.getLastName()).isEqualTo("Demir");
    }

    @Test
    @DisplayName("Profil güncellemesinde boşluklar temizlenmeli")
    void shouldTrimUpdatedProfile() {
        user.updateProfile("  Elif  ", "  Demir  ");

        assertThat(user.getFirstName()).isEqualTo("Elif");
        assertThat(user.getLastName()).isEqualTo("Demir");
    }

    @Test
    @DisplayName("Parola özeti değiştirilebilmeli")
    void shouldChangePassword() {
        user.changePassword("new-encoded-password");

        assertThat(user.getPasswordHash())
                .isEqualTo("new-encoded-password");
    }

    @Test
    @DisplayName("Kullanıcı rolü görevli olarak değiştirilebilmeli")
    void shouldChangeRoleToStaff() {
        user.changeRole(Role.STAFF);

        assertThat(user.getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("Kullanıcı pasif hale getirilebilmeli")
    void shouldDeactivateUser() {
        user.deactivate();

        assertThat(user.isActive()).isFalse();
    }

    @Test
    @DisplayName("Pasif kullanıcı tekrar aktif hale getirilebilmeli")
    void shouldActivateUser() {
        user.deactivate();
        user.activate();

        assertThat(user.isActive()).isTrue();
    }

    @Test
    @DisplayName("Oluşturma zamanı atanmalı")
    void shouldSetCreationTimestamp() {
        user.onCreate();

        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isNotNull();
        assertThat(user.getCreatedAt())
                .isEqualTo(user.getUpdatedAt());
    }

    @Test
    @DisplayName("Güncelleme zamanı atanmalı")
    void shouldSetUpdateTimestamp() {
        user.onUpdate();

        assertThat(user.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Yeni kullanıcının kayıt öncesinde ID değeri olmamalı")
    void shouldHaveNullIdBeforePersistence() {
        assertThat(user.getId()).isNull();
    }
}