package com.bulteslim.item;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;

public record ItemFilterRequest(

        String keyword,

        @Positive(message = "Kategori kimliği pozitif olmalıdır.")
        Long categoryId,

        @Positive(message = "Konum kimliği pozitif olmalıdır.")
        Long locationId,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate startDate,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate endDate,

        ItemType itemType,

        ItemStatus status

) {

    public ItemFilterRequest {

        if (keyword != null) {

            keyword = keyword.strip();

            if (keyword.isEmpty()) {
                keyword = null;
            }
        }
    }

    @AssertTrue(
            message = "Başlangıç tarihi bitiş tarihinden büyük olamaz."
    )
    public boolean isDateRangeValid() {

        if (startDate == null || endDate == null) {
            return true;
        }

        return !startDate.isAfter(endDate);
    }

    public static ItemFilterRequest empty() {

        return new ItemFilterRequest(
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}