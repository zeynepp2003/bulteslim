package com.bulteslim.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Ad alanı zorunludur.")
        @Size(
                min = 2,
                max = 50,
                message = "Ad 2 ile 50 karakter arasında olmalıdır."
        )
        String firstName,

        @NotBlank(message = "Soyad alanı zorunludur.")
        @Size(
                min = 2,
                max = 50,
                message = "Soyad 2 ile 50 karakter arasında olmalıdır."
        )
        String lastName,

        @NotBlank(message = "E-posta alanı zorunludur.")
        @Email(message = "Geçerli bir e-posta adresi giriniz.")
        @Size(
                max = 150,
                message = "E-posta en fazla 150 karakter olabilir."
        )
        String email,

        @NotBlank(message = "Parola alanı zorunludur.")
        String password

) {

    public RegisterRequest {

        if (firstName != null) {
            firstName = firstName.strip();
        }

        if (lastName != null) {
            lastName = lastName.strip();
        }

        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    @AssertTrue(
            message = "Parola en az 8 karakter, bir büyük harf, "
                    + "bir küçük harf ve bir rakam içermeli, "
                    + "72 baytı aşmamalıdır."
    )
    public boolean isPasswordValid() {

        if (password == null || password.isBlank()) {
            return true;
        }

        return password.codePointCount(0, password.length()) >= 8
                && password.getBytes(StandardCharsets.UTF_8).length <= 72
                && password.codePoints().anyMatch(Character::isUpperCase)
                && password.codePoints().anyMatch(Character::isLowerCase)
                && password.codePoints().anyMatch(Character::isDigit);
    }

    @Override
    public String toString() {
        return "RegisterRequest[password=PROTECTED]";
    }
}