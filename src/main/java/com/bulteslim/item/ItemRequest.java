package com.bulteslim.item;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ItemRequest(

        @NotBlank(message = "İlan başlığı zorunludur.")
        @Size(
                min = 5,
                max = 100,
                message = "Başlık 5 ile 100 karakter arasında olmalıdır."
        )
        String title,

        @NotBlank(message = "Açıklama zorunludur.")
        @Size(
                min = 10,
                max = 1000,
                message = "Açıklama 10 ile 1000 karakter arasında olmalıdır."
        )
        String description,

        @NotNull(message = "İlan türü zorunludur.")
        ItemType itemType,

        @NotNull(message = "Kategori zorunludur.")
        @Positive(message = "Kategori kimliği pozitif olmalıdır.")
        Long categoryId,

        @NotNull(message = "Konum zorunludur.")
        @Positive(message = "Konum kimliği pozitif olmalıdır.")
        Long locationId,

        @NotNull(message = "Olay tarihi zorunludur.")
        LocalDate eventDate

) {

    public ItemRequest {

        if (title != null) {
            title = title.strip();
        }

        if (description != null) {
            description = description.strip();
        }
    }
}