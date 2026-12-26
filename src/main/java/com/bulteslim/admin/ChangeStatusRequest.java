package com.bulteslim.admin;

import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(

        @NotNull(message = "Hesap durumu zorunludur.")
        Boolean active

) {
}