package com.bulteslim.delivery;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeliveryRequest(

        @NotNull(
                message = "Kimlik doğrulama bilgisi zorunludur."
        )
        @AssertTrue(
                message = "Teslim alan öğrencinin kimliği "
                        + "doğrulanmalıdır."
        )
        Boolean identityVerified,

        @Size(
                max = 500,
                message = "Teslim notu en fazla "
                        + "500 karakter olabilir."
        )
        String notes

) {

    public DeliveryRequest {

        if (notes != null) {

            notes = notes.isBlank()
                    ? null
                    : notes.strip();
        }
    }
}