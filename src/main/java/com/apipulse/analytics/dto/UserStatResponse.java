package com.apipulse.analytics.dto;

public record UserStatResponse(
        String username,
        long requestCount
) {
}
