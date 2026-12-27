package com.paypilot.backend.domain.razorpay;

public interface RazorpayTokenStorageService {

    String storeTokens(
            Long merchantId,
            String accessToken,
            String refreshToken
    );

    String retrieveAccessToken(Long merchantId, String tokenReference);

    String retrieveRefreshToken(Long merchantId, String tokenReference);
}
