package com.bulteslim.delivery;

import jakarta.validation.constraints.Size;

public record ItemReceiptRequest(

        @Size(
                max = 500,
                message = "Teslim alma notu en fazla "
                        + "500 karakter olmalıdır."
        )
        String notes

) {

    public ItemReceiptRequest {

        notes = notes == null || notes.isBlank()
                ? null
                : notes.strip();
    }
}