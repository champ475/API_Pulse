package com.apipulse.logging;

import com.apipulse.common.PageResponse;
import com.apipulse.logging.dto.RequestLogResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
@Tag(name = "Logs", description = "Search raw request logs (admin only)")
@SecurityRequirement(name = "bearerAuth")
public class LogController {

    private final RequestLogService requestLogService;

    @GetMapping
    public ResponseEntity<PageResponse<RequestLogResponse>> searchLogs(
            @RequestParam(required = false) String endpoint,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20, sort = "timestamp") Pageable pageable) {
        Page<RequestLogResponse> page = requestLogService
                .search(endpoint, method, statusCode, username, from, to, pageable)
                .map(RequestLogResponse::from);
        return ResponseEntity.ok(PageResponse.from(page));
    }
}
