package com.weather.scorelistweb.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

    @Mock
    private OpenWeatherMapClient weatherClient;

    @Mock
    private ReactiveRedisTemplate<String, WeatherResponse> redisTemplate;

    @Mock
    private ReactiveValueOperations<String, WeatherResponse> valueOperations;

    private MeterRegistry meterRegistry;

    private Cache<String, WeatherResponse> l1Cache;

    private WeatherService weatherService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        l1Cache = Caffeine.newBuilder()
                .maximumSize(100)
                .build();
        weatherService = new WeatherService(weatherClient, redisTemplate, meterRegistry, l1Cache);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testGetWeather_CacheHit() {
        // Given
        String city = "London";
        String units = "metric";
        WeatherRequest request = new WeatherRequest(city, null, units);

        WeatherResponse cachedResponse = new WeatherResponse();
        cachedResponse.setName(city);
        cachedResponse.setSource("Cache");

        when(valueOperations.get(anyString())).thenReturn(Mono.just(cachedResponse));

        // When & Then
        StepVerifier.create(weatherService.getWeather(request))
                .expectNextMatches(response ->
                        response.getName().equals(city) &&
                        response.getSource().equals("Cache"))
                .verifyComplete();
    }

    @Test
    void testGetWeather_CacheMiss() {
        // Given
        String city = "London";
        String units = "metric";
        WeatherRequest request = new WeatherRequest(city, null, units);

        WeatherResponse apiResponse = new WeatherResponse();
        apiResponse.setName(city);
        apiResponse.setSource("OpenWeatherMap");

        when(valueOperations.get(anyString())).thenReturn(Mono.empty());
        when(weatherClient.getCurrentWeather(city, units)).thenReturn(Mono.just(apiResponse));
        when(valueOperations.set(anyString(), any(WeatherResponse.class), any(Duration.class)))
                .thenReturn(Mono.just(true));

        // When & Then
        StepVerifier.create(weatherService.getWeather(request))
                .expectNextMatches(response ->
                        response.getName().equals(city) &&
                        response.getSource().equals("OpenWeatherMap"))
                .verifyComplete();
    }
}
