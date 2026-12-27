package com.paypilot.backend.dto.auth;

public record RegistrationResponse(
        String merchantCode,
        String accessToken,
        String tokenType,
        long expiresIn,
        CurrentUserResponse user
) {
}
