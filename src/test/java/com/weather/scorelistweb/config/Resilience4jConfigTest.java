package com.weather.scorelistweb.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class Resilience4jConfigTest {

    private Resilience4jConfig resilience4jConfig;

    @BeforeEach
    void setUp() {
        resilience4jConfig = new Resilience4jConfig();
    }

    @Test
    void circuitBreakerConfig_ShouldReturnConfiguredCircuitBreaker() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config).isNotNull();
    }

    @Test
    void circuitBreakerConfig_ShouldHaveCorrectFailureRateThreshold() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.getFailureRateThreshold()).isEqualTo(50.0f);
    }

    @Test
    void circuitBreakerConfig_ShouldHaveCorrectWaitDurationInOpenState() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.getWaitDurationInOpenState()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void circuitBreakerConfig_ShouldHaveCorrectSlidingWindowSize() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.getSlidingWindowSize()).isEqualTo(10);
    }

    @Test
    void circuitBreakerConfig_ShouldHaveCorrectMinimumNumberOfCalls() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.getMinimumNumberOfCalls()).isEqualTo(5);
    }

    @Test
    void circuitBreakerConfig_ShouldHaveCorrectPermittedNumberOfCallsInHalfOpenState() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.getPermittedNumberOfCallsInHalfOpenState()).isEqualTo(3);
    }

    @Test
    void circuitBreakerConfig_ShouldEnableAutomaticTransitionFromOpenToHalfOpen() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config.isAutomaticTransitionFromOpenToHalfOpenEnabled()).isTrue();
    }

    @Test
    void circuitBreakerConfig_ShouldCreateNewInstanceEachTime() {
        // When
        CircuitBreakerConfig config1 = resilience4jConfig.circuitBreakerConfig();
        CircuitBreakerConfig config2 = resilience4jConfig.circuitBreakerConfig();

        // Then
        assertThat(config1).isNotSameAs(config2);
        // But they should have the same configuration values
        assertThat(config1.getFailureRateThreshold()).isEqualTo(config2.getFailureRateThreshold());
    }

    @Test
    void rateLimiterConfig_ShouldReturnConfiguredRateLimiter() {
        // When
        RateLimiterConfig config = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(config).isNotNull();
    }

    @Test
    void rateLimiterConfig_ShouldHaveCorrectLimitRefreshPeriod() {
        // When
        RateLimiterConfig config = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(config.getLimitRefreshPeriod()).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void rateLimiterConfig_ShouldHaveCorrectLimitForPeriod() {
        // When
        RateLimiterConfig config = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(config.getLimitForPeriod()).isEqualTo(60);
    }

    @Test
    void rateLimiterConfig_ShouldHaveCorrectTimeoutDuration() {
        // When
        RateLimiterConfig config = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(config.getTimeoutDuration()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void rateLimiterConfig_ShouldCreateNewInstanceEachTime() {
        // When
        RateLimiterConfig config1 = resilience4jConfig.rateLimiterConfig();
        RateLimiterConfig config2 = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(config1).isNotSameAs(config2);
        // But they should have the same configuration values
        assertThat(config1.getLimitForPeriod()).isEqualTo(config2.getLimitForPeriod());
    }

    @Test
    void rateLimiterConfig_ShouldAllow60RequestsPerSecond() {
        // When
        RateLimiterConfig config = resilience4jConfig.rateLimiterConfig();

        // Then
        // Verify it matches the documented 60 requests/second rate limit
        assertThat(config.getLimitForPeriod()).isEqualTo(60);
        assertThat(config.getLimitRefreshPeriod()).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void circuitBreakerConfig_ShouldMatchDocumentedSettings() {
        // When
        CircuitBreakerConfig config = resilience4jConfig.circuitBreakerConfig();

        // Then
        // Verify it matches the documented circuit breaker settings
        // Opens after 50% failures in 10 requests, stays open 30s
        assertThat(config.getFailureRateThreshold()).isEqualTo(50.0f);
        assertThat(config.getSlidingWindowSize()).isEqualTo(10);
        assertThat(config.getWaitDurationInOpenState()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void bothConfigs_ShouldBeIndependent() {
        // When
        CircuitBreakerConfig cbConfig = resilience4jConfig.circuitBreakerConfig();
        RateLimiterConfig rlConfig = resilience4jConfig.rateLimiterConfig();

        // Then
        assertThat(cbConfig).isNotNull();
        assertThat(rlConfig).isNotNull();
        // Verify they are different types
        assertThat(cbConfig.getClass()).isNotEqualTo(rlConfig.getClass());
    }
}
