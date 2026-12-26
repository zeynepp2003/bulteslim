package com.bulteslim.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ClaimRequest(

        @NotBlank(
                message = "Sahiplik açıklaması zorunludur."
        )
        @Pattern(
                regexp = "(?s).{20,1000}",
                message = "Sahiplik açıklaması 20 ile 1000 "
                        + "karakter arasında olmalıdır."
        )
        String ownershipDescription

) {

    public ClaimRequest {

        if (ownershipDescription != null) {
            ownershipDescription = ownershipDescription.strip();
        }
    }
}