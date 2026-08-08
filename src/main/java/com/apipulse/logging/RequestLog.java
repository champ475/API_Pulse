package com.apipulse.logging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "request_logs", indexes = {
        @Index(name = "idx_request_logs_created_at", columnList = "created_at"),
        @Index(name = "idx_request_logs_endpoint", columnList = "endpoint"),
        @Index(name = "idx_request_logs_username", columnList = "username")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequestLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = 255)
    private String endpoint;

    @Column(nullable = false)
    private Integer statusCode;

    @Column(nullable = false)
    private Long durationMs;

    @Column(length = 150)
    private String username;

    @Column(length = 64)
    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    private Instant timestamp;
}
