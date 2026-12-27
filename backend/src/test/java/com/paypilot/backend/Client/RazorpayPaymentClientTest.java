package com.paypilot.backend.client;

import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class RazorpayPaymentClientTest {

    private static final String ACCESS_TOKEN = "test-access-token";

    private static final Instant FROM =
            Instant.parse("2026-01-01T00:00:00Z");

    private static final Instant TO =
            Instant.parse("2026-01-02T00:00:00Z");

    private MockRestServiceServer server;
    private LiveRazorpayPaymentFetcher client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer.bindTo(builder).build();

        client = new LiveRazorpayPaymentFetcher(builder);
    }

    @Test
    void shouldFetchPaymentsAndMapResponse() {
        server.expect(requestTo(
                        "https://api.razorpay.com/v1/payments"
                                + "?from=1767225600"
                                + "&to=1767312000"
                                + "&count=100"
                                + "&skip=0"
                ))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ACCESS_TOKEN
                ))
                .andRespond(withSuccess("""
                        {
                          "entity": "collection",
                          "count": 1,
                          "items": [
                            {
                              "id": "pay_test_123",
                              "amount": 150000,
                              "currency": "INR",
                              "status": "captured",
                              "order_id": "order_test_123",
                              "method": "card",
                              "captured": true,
                              "international": false,
                              "amount_refunded": 0,
                              "refund_status": null,
                              "description": "Test payment",
                              "email": "customer@example.com",
                              "contact": "9999999999",
                              "fee": 3540,
                              "tax": 540,
                              "error_code": null,
                              "error_description": null,
                              "error_source": null,
                              "error_reason": null,
                              "created_at": 1767225600,
                              "notes": {
                                "reference": "test-reference"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        RazorpayPaymentCollection result = client.fetchPayments(
                ACCESS_TOKEN,
                FROM,
                TO,
                100,
                0
        );

        assertEquals("collection", result.entity());
        assertEquals(1, result.count());
        assertEquals(1, result.items().size());

        var payment = result.items().get(0);

        assertEquals("pay_test_123", payment.id());
        assertEquals(150000L, payment.amount());
        assertEquals("INR", payment.currency());
        assertEquals("captured", payment.status());
        assertEquals("order_test_123", payment.orderId());
        assertEquals("card", payment.method());
        assertTrue(payment.captured());
        assertEquals(3540L, payment.fee());
        assertEquals(540L, payment.tax());
        assertEquals(1767225600L, payment.createdAt());
        assertEquals(
                "test-reference",
                payment.notes().get("reference").asText()
        );

        server.verify();
    }

    @Test
    void shouldRejectBlankAccessToken() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.fetchPayments(
                        " ",
                        FROM,
                        TO,
                        100,
                        0
                )
        );

        server.verify();
    }

    @Test
    void shouldRejectInvalidPaginationParameters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.fetchPayments(
                        ACCESS_TOKEN,
                        FROM,
                        TO,
                        101,
                        0
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> client.fetchPayments(
                        ACCESS_TOKEN,
                        FROM,
                        TO,
                        100,
                        -1
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> client.fetchPayments(
                        ACCESS_TOKEN,
                        TO,
                        FROM,
                        100,
                        0
                )
        );

        server.verify();
    }

    @Test
    void shouldRejectUnsuccessfulResponseWithoutLeakingToken() {
        server.expect(requestTo(
                        "https://api.razorpay.com/v1/payments"
                                + "?from=1767225600"
                                + "&to=1767312000"
                                + "&count=100"
                                + "&skip=0"
                ))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.fetchPayments(
                        ACCESS_TOKEN,
                        FROM,
                        TO,
                        100,
                        0
                )
        );

        assertFalse(
                exception.getMessage().contains(ACCESS_TOKEN)
        );

        server.verify();
    }

    @Test
    void shouldRejectInvalidCollectionResponse() {
        server.expect(requestTo(
                        "https://api.razorpay.com/v1/payments"
                                + "?from=1767225600"
                                + "&to=1767312000"
                                + "&count=100"
                                + "&skip=0"
                ))
                .andRespond(withSuccess("""
                        {
                          "entity": "invalid",
                          "count": 0,
                          "items": []
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThrows(
                IllegalStateException.class,
                () -> client.fetchPayments(
                        ACCESS_TOKEN,
                        FROM,
                        TO,
                        100,
                        0
                )
        );

        server.verify();
    }
}