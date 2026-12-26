package com.bulteslim.user;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(

        @NotBlank(message = "Mevcut parola zorunludur.")
        String currentPassword,

        @NotBlank(message = "Yeni parola zorunludur.")
        String newPassword

) {

    @AssertTrue(
            message = "Yeni parola en az 8 karakter, "
                    + "bir büyük harf, bir küçük harf ve "
                    + "bir rakam içermeli, 72 baytı aşmamalıdır."
    )
    public boolean isNewPasswordValid() {

        if (newPassword == null || newPassword.isBlank()) {
            return true;
        }

        return newPassword.codePointCount(
                0,
                newPassword.length()
        ) >= 8
                && newPassword.getBytes(
                        StandardCharsets.UTF_8
                ).length <= 72
                && newPassword.codePoints()
                        .anyMatch(Character::isUpperCase)
                && newPassword.codePoints()
                        .anyMatch(Character::isLowerCase)
                && newPassword.codePoints()
                        .anyMatch(Character::isDigit);
    }

    @AssertTrue(
            message = "Yeni parola mevcut paroladan farklı olmalıdır."
    )
    public boolean isPasswordDifferent() {

        if (currentPassword == null || newPassword == null) {
            return true;
        }

        return !currentPassword.equals(newPassword);
    }

    @Override
    public String toString() {
        return "ChangePasswordRequest[passwords=PROTECTED]";
    }
}