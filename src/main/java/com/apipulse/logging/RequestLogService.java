package com.apipulse.logging;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RequestLogService {

    private static final Logger log = LoggerFactory.getLogger(RequestLogService.class);

    private final RequestLogRepository requestLogRepository;

    @Async("requestLogExecutor")
    @Transactional
    public void logAsync(String method, String endpoint, int statusCode, long durationMs,
                          String username, String ipAddress, Instant timestamp) {
        try {
            RequestLog entry = RequestLog.builder()
                    .method(method)
                    .endpoint(endpoint)
                    .statusCode(statusCode)
                    .durationMs(durationMs)
                    .username(username)
                    .ipAddress(ipAddress)
                    .timestamp(timestamp)
                    .build();
            requestLogRepository.save(entry);
        } catch (Exception e) {
            log.warn("Failed to persist request log for {} {}: {}", method, endpoint, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<RequestLog> search(String endpoint, String method, Integer statusCode, String username,
                                    Instant from, Instant to, Pageable pageable) {
        return requestLogRepository.findAll(
                RequestLogSpecifications.filter(endpoint, method, statusCode, username, from, to), pageable);
    }
}
