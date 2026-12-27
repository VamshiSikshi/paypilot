package com.paypilot.backend.client;

import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Objects;

@Component
@ConditionalOnProperty(
        prefix = "paypilot.razorpay.sync",
        name = "mode",
        havingValue = "live"
)
public class LiveRazorpayPaymentFetcher implements RazorpayPaymentFetcher {

    private static final String BASE_URL = "https://api.razorpay.com";
    private static final int MAX_PAGE_SIZE = 100;

    private final RestClient restClient;

    public LiveRazorpayPaymentFetcher(RestClient.Builder builder) {
        this.restClient = Objects.requireNonNull(builder)
                .baseUrl(BASE_URL)
                .build();
    }

    @Override
    public RazorpayPaymentCollection fetchPayments(
            String accessToken,
            Instant from,
            Instant to,
            int count,
            int skip
    ) {
        validateRequest(accessToken, from, to, count, skip);

        try {
            RazorpayPaymentCollection response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/payments")
                            .queryParam("from", from.getEpochSecond())
                            .queryParam("to", to.getEpochSecond())
                            .queryParam("count", count)
                            .queryParam("skip", skip)
                            .build()
                    )
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + accessToken
                    )
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::isError,
                            (request, responseBody) -> {
                                throw new IllegalStateException(
                                        "Razorpay payment API returned HTTP "
                                                + responseBody.getStatusCode().value()
                                );
                            }
                    )
                    .body(RazorpayPaymentCollection.class);

            if (response == null
                    || !"collection".equals(response.entity())
                    || response.count() == null
                    || response.count() < 0
                    || response.items() == null) {
                throw new IllegalStateException(
                        "Razorpay returned an invalid payment collection"
                );
            }

            return response;

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to fetch payments from Razorpay"
            );
        }
    }

    private void validateRequest(
            String accessToken,
            Instant from,
            Instant to,
            int count,
            int skip
    ) {
        if (!StringUtils.hasText(accessToken)) {
            throw new IllegalArgumentException(
                    "Razorpay access token must not be blank"
            );
        }

        Objects.requireNonNull(from, "From timestamp is required");
        Objects.requireNonNull(to, "To timestamp is required");

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "From timestamp must not be after to timestamp"
            );
        }

        if (count < 1 || count > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Payment page size must be between 1 and 100"
            );
        }

        if (skip < 0) {
            throw new IllegalArgumentException(
                    "Payment pagination offset must not be negative"
            );
        }
    }
}