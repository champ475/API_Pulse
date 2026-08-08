package com.apipulse.analytics.dto;

import java.time.Instant;

public record TimelinePointResponse(
        Instant bucket,
        long requestCount
) {
}
