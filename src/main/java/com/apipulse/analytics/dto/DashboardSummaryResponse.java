package com.apipulse.analytics.dto;

import java.time.Instant;

public record DashboardSummaryResponse(
        long totalRequests,
        double averageResponseTimeMs,
        long errorCount,
        double errorRatePercent,
        Instant from,
        Instant to
) {
}
