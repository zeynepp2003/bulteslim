package com.bulteslim.auth;

import com.bulteslim.user.UserResponse;

public record TokenResponse(

        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user

) {

    @Override
    public String toString() {
        return "TokenResponse[accessToken=PROTECTED]";
    }
}