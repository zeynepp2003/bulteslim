package com.bulteslim.item;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RemoveItemRequest(

        @NotBlank(
                message = "İlan kaldırma gerekçesi zorunludur."
        )
        @Size(
                min = 10,
                max = 500,
                message = "Gerekçe 10 ile 500 karakter arasında olmalıdır."
        )
        String reason

) {

    public RemoveItemRequest {

        if (reason != null) {
            reason = reason.strip();
        }
    }
}