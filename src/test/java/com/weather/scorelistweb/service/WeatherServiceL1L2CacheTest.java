package com.weather.scorelistweb.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.weather.scorelistweb.client.OpenWeatherMapClient;
import com.weather.scorelistweb.dto.WeatherRequest;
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

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherServiceL1L2CacheTest {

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
    void testGetWeather_L1CacheHit() {
        // Given
        String city = "London";
        String units = "metric";
        WeatherRequest request = new WeatherRequest(city, null, units);

        WeatherResponse l1Response = new WeatherResponse();
        l1Response.setName(city);

        when(l1Cache.getIfPresent(anyString())).thenReturn(l1Response);

        // When & Then
        StepVerifier.create(weatherService.getWeather(request))
                .expectNextMatches(response ->
                        response.getName().equals(city) &&
                        response.getSource().equals("L1 Cache"))
                .verifyComplete();

        // Verify L1 cache was checked, but not L2 or API
        verify(l1Cache, times(1)).getIfPresent(anyString());
        verify(redisTemplate, never()).opsForValue();
        verify(weatherClient, never()).getCurrentWeather(anyString(), anyString());

        // Verify metrics
        assertThat(meterRegistry.counter("weather.cache.l1.hit").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("weather.cache.l1.miss").count()).isEqualTo(0.0);
    }

    @Test
    void testGetWeather_L1Miss_L2Hit() {
        // Given
        String city = "London";
        String units = "metric";
        WeatherRequest request = new WeatherRequest(city, null, units);

        WeatherResponse l2Response = new WeatherResponse();
        l2Response.setName(city);

        when(l1Cache.getIfPresent(anyString())).thenReturn(null);
        when(valueOperations.get(anyString())).thenReturn(Mono.just(l2Response));

        // When & Then
        StepVerifier.create(weatherService.getWeather(request))
                .expectNextMatches(response ->
                        response.getName().equals(city) &&
                        response.getSource().equals("L2 Cache"))
                .verifyComplete();

        // Verify L1 miss, L2 hit, no API call
        verify(l1Cache, times(1)).getIfPresent(anyString());
        verify(l1Cache, times(1)).put(anyString(), any(WeatherResponse.class)); // Should populate L1
        verify(valueOperations, times(1)).get(anyString());
        verify(weatherClient, never()).getCurrentWeather(anyString(), anyString());

        // Verify metrics
        assertThat(meterRegistry.counter("weather.cache.l1.miss").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("weather.cache.l2.hit").count()).isEqualTo(1.0);
    }

    @Test
    void testGetWeather_L1Miss_L2Miss_ApiCall() {
        // Given
        String city = "London";
        String units = "metric";
        WeatherRequest request = new WeatherRequest(city, null, units);

        WeatherResponse apiResponse = new WeatherResponse();
        apiResponse.setName(city);

        when(l1Cache.getIfPresent(anyString())).thenReturn(null);
        when(valueOperations.get(anyString())).thenReturn(Mono.empty());
        when(weatherClient.getCurrentWeather(city, units)).thenReturn(Mono.just(apiResponse));
        when(valueOperations.set(anyString(), any(WeatherResponse.class), any(Duration.class)))
                .thenReturn(Mono.just(true));

        // When & Then
        StepVerifier.create(weatherService.getWeather(request))
                .expectNextMatches(response -> response.getName().equals(city))
                .verifyComplete();

        // Verify L1 miss, L2 miss, API call, both caches populated
        verify(l1Cache, times(1)).getIfPresent(anyString());
        verify(l1Cache, times(1)).put(anyString(), any(WeatherResponse.class));
        verify(valueOperations, times(1)).get(anyString());
        verify(valueOperations, times(1)).set(anyString(), any(WeatherResponse.class), any(Duration.class));
        verify(weatherClient, times(1)).getCurrentWeather(city, units);

        // Verify metrics
        assertThat(meterRegistry.counter("weather.cache.l1.miss").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("weather.cache.l2.miss").count()).isEqualTo(1.0);
        assertThat(meterRegistry.counter("weather.cache.miss").count()).isEqualTo(1.0);
    }

    @Test
    void testEvictCache_BothCaches() {
        // Given
        String city = "London";
        String units = "metric";

        when(redisTemplate.delete(anyString())).thenReturn(Mono.just(1L));

        // When & Then
        StepVerifier.create(weatherService.evictCache(city, units))
                .expectNext(true)
                .verifyComplete();

        // Verify both caches were evicted
        verify(l1Cache, times(1)).invalidate(anyString());
        verify(redisTemplate, times(1)).delete(anyString());
    }

    @Test
    void testGetWeatherByCoordinates_L1Hit() {
        // Given
        Double lat = 51.5074;
        Double lon = -0.1278;
        String units = "metric";

        WeatherResponse l1Response = new WeatherResponse();
        WeatherResponse.Coordinates coord = new WeatherResponse.Coordinates();
        coord.setLat(lat);
        coord.setLon(lon);
        l1Response.setCoord(coord);

        when(l1Cache.getIfPresent(anyString())).thenReturn(l1Response);

        // When & Then
        StepVerifier.create(weatherService.getWeatherByCoordinates(lat, lon, units))
                .expectNextMatches(response ->
                        response.getCoord().getLat().equals(lat) &&
                        response.getSource().equals("L1 Cache"))
                .verifyComplete();

        // Verify only L1 was checked
        verify(l1Cache, times(1)).getIfPresent(anyString());
        verify(redisTemplate, never()).opsForValue();
    }
}
