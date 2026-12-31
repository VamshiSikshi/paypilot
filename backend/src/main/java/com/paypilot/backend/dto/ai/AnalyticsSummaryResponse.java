package com.paypilot.backend.dto.ai;

public record AnalyticsSummaryResponse(
        String summary,
        String source,
        AnalyticsSummaryRequest metrics
) {
}
