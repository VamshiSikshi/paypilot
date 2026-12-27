package com.paypilot.backend.client;

import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentCollection;
import com.paypilot.backend.domain.razorpay.dto.RazorpayPaymentItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Component
@ConditionalOnProperty(
        prefix = "paypilot.razorpay.sync",
        name = "mode",
        havingValue = "fixture",
        matchIfMissing = true
)
public class FixtureRazorpayPaymentFetcher implements RazorpayPaymentFetcher {

    private final JsonMapper jsonMapper;
    private final Resource fixtureResource;

    public FixtureRazorpayPaymentFetcher(
            ResourceLoader resourceLoader,
            @Value("${paypilot.razorpay.sync.fixture-resource:classpath:fixtures/razorpay/payments-baseline.json}")
            String fixtureLocation
    ) {
        this.jsonMapper = JsonMapper.builder().build();
        this.fixtureResource = Objects.requireNonNull(resourceLoader)
                .getResource(fixtureLocation);
    }

    @Override
    public RazorpayPaymentCollection fetchPayments(
            String accessToken,
            Instant from,
            Instant to,
            int count,
            int skip
    ) {
        RazorpayPaymentCollection loaded = loadCollection();
        List<RazorpayPaymentItem> items = loaded.items() == null
                ? List.of()
                : loaded.items();

        if (skip < 0 || skip >= items.size()) {
            return new RazorpayPaymentCollection("collection", 0, List.of());
        }

        int end = Math.min(items.size(), skip + count);
        List<RazorpayPaymentItem> page = items.subList(skip, end);
        return new RazorpayPaymentCollection("collection", page.size(), page);
    }

    private RazorpayPaymentCollection loadCollection() {
        try (InputStream in = fixtureResource.getInputStream()) {
            RazorpayPaymentCollection collection =
                    jsonMapper.readValue(in, RazorpayPaymentCollection.class);
            if (collection == null || !"collection".equals(collection.entity())) {
                throw new IllegalStateException("Invalid fixture payment collection");
            }
            return collection;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to load Razorpay fixture payments", ex);
        }
    }
}