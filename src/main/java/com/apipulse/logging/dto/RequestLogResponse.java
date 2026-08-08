package com.apipulse.logging.dto;

import com.apipulse.logging.RequestLog;

import java.time.Instant;

public record RequestLogResponse(
        Long id,
        String method,
        String endpoint,
        Integer statusCode,
        Long durationMs,
        String username,
        String ipAddress,
        Instant timestamp
) {

    public static RequestLogResponse from(RequestLog log) {
        return new RequestLogResponse(log.getId(), log.getMethod(), log.getEndpoint(), log.getStatusCode(),
                log.getDurationMs(), log.getUsername(), log.getIpAddress(), log.getTimestamp());
    }
}
