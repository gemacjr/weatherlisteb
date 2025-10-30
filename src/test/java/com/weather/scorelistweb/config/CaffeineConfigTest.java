package com.weather.scorelistweb.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.weather.scorelistweb.dto.WeatherResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class CaffeineConfigTest {

    private CaffeineConfig caffeineConfig;
    private MeterRegistry meterRegistry;

    @BeforeEach
    void setUp() {
        caffeineConfig = new CaffeineConfig();
        meterRegistry = new SimpleMeterRegistry();

        // Set config values
        ReflectionTestUtils.setField(caffeineConfig, "l1MaxSize", 100L);
        ReflectionTestUtils.setField(caffeineConfig, "l1ExpireMinutes", 1L);
    }

    @Test
    void testWeatherL1CacheCreation() {
        // When
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        // Then
        assertThat(cache).isNotNull();
        assertThat(cache.estimatedSize()).isEqualTo(0);
    }

    @Test
    void testCacheMaxSize() {
        // Given
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        // When - Add items up to max size
        for (int i = 0; i < 100; i++) {
            WeatherResponse response = new WeatherResponse();
            response.setName("City" + i);
            cache.put("key" + i, response);
        }

        // Then
        assertThat(cache.estimatedSize()).isEqualTo(100);

        // When - Add one more (should evict oldest)
        WeatherResponse response = new WeatherResponse();
        response.setName("City101");
        cache.put("key101", response);

        // Then
        assertThat(cache.estimatedSize()).isLessThanOrEqualTo(100);
    }

    @Test
    void testCacheExpiration() {
        // Given
        ReflectionTestUtils.setField(caffeineConfig, "l1ExpireMinutes", 0L); // Expire immediately for testing
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        WeatherResponse response = new WeatherResponse();
        response.setName("London");
        cache.put("test-key", response);

        // When - Wait for expiration
        await().atMost(Duration.ofSeconds(2))
                .until(() -> cache.getIfPresent("test-key") == null);

        // Then
        assertThat(cache.getIfPresent("test-key")).isNull();
    }

    @Test
    void testCacheStats() {
        // Given
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        WeatherResponse response = new WeatherResponse();
        response.setName("London");
        cache.put("london", response);

        // When
        cache.getIfPresent("london"); // Hit
        cache.getIfPresent("paris");  // Miss

        // Then
        assertThat(cache.stats().hitCount()).isEqualTo(1);
        assertThat(cache.stats().missCount()).isEqualTo(1);
        assertThat(cache.stats().hitRate()).isGreaterThan(0.0);
    }

    @Test
    void testCachePutAndGet() {
        // Given
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        WeatherResponse response = new WeatherResponse();
        response.setName("London");
        response.setSource("Test");

        // When
        cache.put("london:metric", response);
        WeatherResponse retrieved = cache.getIfPresent("london:metric");

        // Then
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getName()).isEqualTo("London");
        assertThat(retrieved.getSource()).isEqualTo("Test");
    }

    @Test
    void testCacheInvalidate() {
        // Given
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        WeatherResponse response = new WeatherResponse();
        response.setName("London");
        cache.put("london", response);

        // When
        cache.invalidate("london");

        // Then
        assertThat(cache.getIfPresent("london")).isNull();
    }

    @Test
    void testCacheInvalidateAll() {
        // Given
        Cache<String, WeatherResponse> cache = caffeineConfig.weatherL1Cache(meterRegistry);

        for (int i = 0; i < 10; i++) {
            WeatherResponse response = new WeatherResponse();
            response.setName("City" + i);
            cache.put("key" + i, response);
        }

        assertThat(cache.estimatedSize()).isEqualTo(10);

        // When
        cache.invalidateAll();

        // Then
        assertThat(cache.estimatedSize()).isEqualTo(0);
    }
}
