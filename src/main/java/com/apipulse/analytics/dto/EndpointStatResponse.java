package com.apipulse.analytics.dto;

public record EndpointStatResponse(
        String endpoint,
        String method,
        long requestCount,
        double averageDurationMs
) {
}
