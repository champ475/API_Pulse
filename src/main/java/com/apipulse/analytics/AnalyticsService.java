package com.apipulse.analytics;

import com.apipulse.analytics.dto.DashboardSummaryResponse;
import com.apipulse.analytics.dto.EndpointStatResponse;
import com.apipulse.analytics.dto.StatusDistributionResponse;
import com.apipulse.analytics.dto.TimelinePointResponse;
import com.apipulse.analytics.dto.UserStatResponse;
import com.apipulse.common.exception.BadRequestException;
import com.apipulse.logging.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final long DEFAULT_RANGE_HOURS = 24;
    private static final int DEFAULT_LIMIT = 5;
    private static final Set<String> ALLOWED_GRANULARITIES = Set.of("hour", "day");

    private final RequestLogRepository requestLogRepository;

    public DashboardSummaryResponse getSummary(Instant from, Instant to) {
        Instant[] range = resolveRange(from, to);
        long total = requestLogRepository.countTotalRequests(range[0], range[1]);
        double avgDuration = requestLogRepository.averageResponseTime(range[0], range[1]);
        long errors = requestLogRepository.countErrorRequests(range[0], range[1]);
        double errorRate = total == 0 ? 0.0 : (errors * 100.0) / total;
        return new DashboardSummaryResponse(total, round(avgDuration), errors, round(errorRate), range[0], range[1]);
    }

    public List<StatusDistributionResponse> getStatusDistribution(Instant from, Instant to) {
        Instant[] range = resolveRange(from, to);
        return requestLogRepository.statusCodeDistribution(range[0], range[1]).stream()
                .map(row -> new StatusDistributionResponse(((Number) row[0]).intValue(), ((Number) row[1]).longValue()))
                .toList();
    }

    public List<EndpointStatResponse> getTopEndpoints(Instant from, Instant to, Integer limit) {
        Instant[] range = resolveRange(from, to);
        Pageable pageable = PageRequest.of(0, resolveLimit(limit));
        return requestLogRepository.mostUsedEndpoints(range[0], range[1], pageable).stream()
                .map(row -> new EndpointStatResponse(
                        (String) row[0], (String) row[1], ((Number) row[2]).longValue(), round(((Number) row[3]).doubleValue())))
                .toList();
    }

    public List<EndpointStatResponse> getSlowestEndpoints(Instant from, Instant to, Integer limit) {
        Instant[] range = resolveRange(from, to);
        Pageable pageable = PageRequest.of(0, resolveLimit(limit));
        return requestLogRepository.slowestEndpoints(range[0], range[1], pageable).stream()
                .map(row -> new EndpointStatResponse(
                        (String) row[0], (String) row[1], ((Number) row[3]).longValue(), round(((Number) row[2]).doubleValue())))
                .toList();
    }

    public List<UserStatResponse> getTopUsers(Instant from, Instant to, Integer limit) {
        Instant[] range = resolveRange(from, to);
        Pageable pageable = PageRequest.of(0, resolveLimit(limit));
        return requestLogRepository.topUsers(range[0], range[1], pageable).stream()
                .map(row -> new UserStatResponse((String) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    public List<TimelinePointResponse> getTrafficTimeline(Instant from, Instant to, String granularity) {
        String resolvedGranularity = granularity == null ? "hour" : granularity.toLowerCase();
        if (!ALLOWED_GRANULARITIES.contains(resolvedGranularity)) {
            throw new BadRequestException("granularity must be one of " + ALLOWED_GRANULARITIES);
        }
        Instant[] range = resolveRange(from, to);
        return requestLogRepository.trafficTimeline(resolvedGranularity, range[0], range[1]).stream()
                .map(row -> new TimelinePointResponse(toInstant(row[0]), ((Number) row[1]).longValue()))
                .toList();
    }

    private Instant[] resolveRange(Instant from, Instant to) {
        Instant resolvedTo = to != null ? to : Instant.now();
        Instant resolvedFrom = from != null ? from : resolvedTo.minus(DEFAULT_RANGE_HOURS, ChronoUnit.HOURS);
        if (resolvedFrom.isAfter(resolvedTo)) {
            throw new BadRequestException("'from' must be before 'to'");
        }
        return new Instant[]{resolvedFrom, resolvedTo};
    }

    private int resolveLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, 50);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Instant toInstant(Object value) {
        return switch (value) {
            case Instant instant -> instant;
            case Timestamp timestamp -> timestamp.toInstant();
            case OffsetDateTime offsetDateTime -> offsetDateTime.toInstant();
            case null, default -> throw new IllegalStateException("Unsupported timestamp type: " +
                    (value == null ? "null" : value.getClass()));
        };
    }
}
