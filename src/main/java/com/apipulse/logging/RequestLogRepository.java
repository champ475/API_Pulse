package com.apipulse.logging;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface RequestLogRepository extends JpaRepository<RequestLog, Long>, JpaSpecificationExecutor<RequestLog> {

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.timestamp BETWEEN :from AND :to")
    long countTotalRequests(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COALESCE(AVG(r.durationMs), 0) FROM RequestLog r WHERE r.timestamp BETWEEN :from AND :to")
    double averageResponseTime(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.timestamp BETWEEN :from AND :to AND r.statusCode >= 400")
    long countErrorRequests(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT r.statusCode AS statusCode, COUNT(r) AS cnt FROM RequestLog r " +
            "WHERE r.timestamp BETWEEN :from AND :to GROUP BY r.statusCode ORDER BY r.statusCode")
    List<Object[]> statusCodeDistribution(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT r.endpoint AS endpoint, r.method AS method, COUNT(r) AS cnt, AVG(r.durationMs) AS avgDuration " +
            "FROM RequestLog r WHERE r.timestamp BETWEEN :from AND :to " +
            "GROUP BY r.endpoint, r.method ORDER BY cnt DESC")
    List<Object[]> mostUsedEndpoints(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("SELECT r.endpoint AS endpoint, r.method AS method, AVG(r.durationMs) AS avgDuration, COUNT(r) AS cnt " +
            "FROM RequestLog r WHERE r.timestamp BETWEEN :from AND :to " +
            "GROUP BY r.endpoint, r.method ORDER BY avgDuration DESC")
    List<Object[]> slowestEndpoints(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("SELECT r.username AS username, COUNT(r) AS cnt FROM RequestLog r " +
            "WHERE r.timestamp BETWEEN :from AND :to AND r.username IS NOT NULL " +
            "GROUP BY r.username ORDER BY cnt DESC")
    List<Object[]> topUsers(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query(value = "SELECT date_trunc(:granularity, created_at) AS bucket, COUNT(*) AS cnt " +
            "FROM request_logs WHERE created_at BETWEEN :from AND :to " +
            "GROUP BY bucket ORDER BY bucket", nativeQuery = true)
    List<Object[]> trafficTimeline(@Param("granularity") String granularity, @Param("from") Instant from, @Param("to") Instant to);
}
