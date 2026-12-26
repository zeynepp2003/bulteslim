package com.bulteslim.security;

import java.time.Instant;

public record TokenDetails(
        String tokenId,
        Instant expiresAt
) {
}