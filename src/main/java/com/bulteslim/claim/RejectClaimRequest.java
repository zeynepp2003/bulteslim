package com.bulteslim.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RejectClaimRequest(

        @NotBlank(
                message = "Ret gerekçesi zorunludur."
        )
        @Pattern(
                regexp = "(?s).{10,500}",
                message = "Ret gerekçesi 10 ile 500 "
                        + "karakter arasında olmalıdır."
        )
        String reason

) {

    public RejectClaimRequest {

        if (reason != null) {
            reason = reason.strip();
        }
    }
}