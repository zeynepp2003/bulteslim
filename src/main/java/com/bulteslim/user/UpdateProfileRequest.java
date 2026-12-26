package com.bulteslim.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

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
        String lastName

) {

    public UpdateProfileRequest {

        if (firstName != null) {
            firstName = firstName.strip();
        }

        if (lastName != null) {
            lastName = lastName.strip();
        }
    }
}