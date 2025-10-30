package com.weather.scorelistweb.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.weather.scorelistweb.client.OpenWeatherMapClient;
import com.weather.scorelistweb.dto.WeatherResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherServiceCacheEvictionTest {

    @Mock
    private OpenWeatherMapClient weatherClient;

    @Mock
    private ReactiveRedisTemplate<String, WeatherResponse> redisTemplate;

    @Mock
    private ReactiveValueOperations<String, WeatherResponse> valueOperations;

    @Mock
    private Cache<String, WeatherResponse> l1Cache;

    private MeterRegistry meterRegistry;
    private WeatherService weatherService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        weatherService = new WeatherService(weatherClient, redisTemplate, meterRegistry, l1Cache);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testEvictCache_BothCachesEvicted() {
        // Given
        String city = "London";
        String units = "metric";

        when(redisTemplate.delete(anyString())).thenReturn(Mono.just(1L));

        // When & Then
        StepVerifier.create(weatherService.evictCache(city, units))
                .expectNext(true)
                .verifyComplete();

        // Verify both caches were invalidated
        verify(l1Cache, times(1)).invalidate(anyString());
        verify(redisTemplate, times(1)).delete(anyString());
    }

    @Test
    void testEvictCache_RedisKeyNotFound() {
        // Given
        String city = "NonExistentCity";
        String units = "metric";

        when(redisTemplate.delete(anyString())).thenReturn(Mono.just(0L));

        // When & Then
        StepVerifier.create(weatherService.evictCache(city, units))
                .expectNext(false)
                .verifyComplete();

        // L1 should still be invalidated even if Redis key doesn't exist
        verify(l1Cache, times(1)).invalidate(anyString());
    }

    @Test
    void testEvictCache_MetricsRecorded() {
        // Given
        String city = "London";
        String units = "metric";

        when(redisTemplate.delete(anyString())).thenReturn(Mono.just(1L));

        // When
        StepVerifier.create(weatherService.evictCache(city, units))
                .expectNext(true)
                .verifyComplete();

        // Then
        assertThat(meterRegistry.counter("weather.cache.evicted").count()).isEqualTo(1.0);
    }

    @Test
    void testEvictAllL1Cache() {
        // When
        weatherService.evictAllL1Cache();

        // Then
        verify(l1Cache, times(1)).invalidateAll();
    }

    @Test
    void testGetL1CacheSize() {
        // Given
        when(l1Cache.estimatedSize()).thenReturn(42L);

        // When
        long size = weatherService.getL1CacheSize();

        // Then
        assertThat(size).isEqualTo(42L);
        verify(l1Cache, times(1)).estimatedSize();
    }
}
