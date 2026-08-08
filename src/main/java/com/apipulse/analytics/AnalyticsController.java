package com.apipulse.analytics;

import com.apipulse.analytics.dto.DashboardSummaryResponse;
import com.apipulse.analytics.dto.EndpointStatResponse;
import com.apipulse.analytics.dto.StatusDistributionResponse;
import com.apipulse.analytics.dto.TimelinePointResponse;
import com.apipulse.analytics.dto.UserStatResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Dashboard analytics (admin only)")
@SecurityRequirement(name = "bearerAuth")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(analyticsService.getSummary(from, to));
    }

    @GetMapping("/status-distribution")
    public ResponseEntity<List<StatusDistributionResponse>> getStatusDistribution(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(analyticsService.getStatusDistribution(from, to));
    }

    @GetMapping("/top-endpoints")
    public ResponseEntity<List<EndpointStatResponse>> getTopEndpoints(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(analyticsService.getTopEndpoints(from, to, limit));
    }

    @GetMapping("/slowest-endpoints")
    public ResponseEntity<List<EndpointStatResponse>> getSlowestEndpoints(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(analyticsService.getSlowestEndpoints(from, to, limit));
    }

    @GetMapping("/top-users")
    public ResponseEntity<List<UserStatResponse>> getTopUsers(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(analyticsService.getTopUsers(from, to, limit));
    }

    @GetMapping("/traffic-timeline")
    public ResponseEntity<List<TimelinePointResponse>> getTrafficTimeline(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) String granularity) {
        return ResponseEntity.ok(analyticsService.getTrafficTimeline(from, to, granularity));
    }
}
