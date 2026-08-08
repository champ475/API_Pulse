package com.apipulse.analytics.dto;

public record StatusDistributionResponse(
        int statusCode,
        long count
) {
}
