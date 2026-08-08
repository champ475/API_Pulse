package com.apipulse.logging;

import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class RequestLogSpecifications {

    private RequestLogSpecifications() {
    }

    public static Specification<RequestLog> endpointContains(String endpoint) {
        return (root, query, cb) -> endpoint == null || endpoint.isBlank()
                ? null
                : cb.like(cb.lower(root.get("endpoint")), "%" + endpoint.toLowerCase() + "%");
    }

    public static Specification<RequestLog> hasMethod(String method) {
        return (root, query, cb) -> method == null || method.isBlank()
                ? null
                : cb.equal(cb.upper(root.get("method")), method.toUpperCase());
    }

    public static Specification<RequestLog> hasStatusCode(Integer statusCode) {
        return (root, query, cb) -> statusCode == null ? null : cb.equal(root.get("statusCode"), statusCode);
    }

    public static Specification<RequestLog> hasUsername(String username) {
        return (root, query, cb) -> username == null || username.isBlank()
                ? null
                : cb.equal(root.get("username"), username);
    }

    public static Specification<RequestLog> timestampAfter(Instant from) {
        return (root, query, cb) -> from == null ? null : cb.greaterThanOrEqualTo(root.get("timestamp"), from);
    }

    public static Specification<RequestLog> timestampBefore(Instant to) {
        return (root, query, cb) -> to == null ? null : cb.lessThanOrEqualTo(root.get("timestamp"), to);
    }

    public static Specification<RequestLog> filter(String endpoint, String method, Integer statusCode,
                                                     String username, Instant from, Instant to) {
        return Specification.allOf(
                endpointContains(endpoint),
                hasMethod(method),
                hasStatusCode(statusCode),
                hasUsername(username),
                timestampAfter(from),
                timestampBefore(to)
        );
    }
}
