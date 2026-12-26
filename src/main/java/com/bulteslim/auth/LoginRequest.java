package com.bulteslim.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record LoginRequest(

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

    public LoginRequest {

        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public String toString() {
        return "LoginRequest[password=PROTECTED]";
    }
}