package com.weather.scorelistweb.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.weather.scorelistweb.client.OpenWeatherMapClient;
import com.weather.scorelistweb.dto.BulkWeatherRequest;
import com.weather.scorelistweb.dto.BulkWeatherResponse;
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
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherServiceBulkTest {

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
    void testGetBulkWeather_AllSuccess() {
        // Given
        List<String> cities = Arrays.asList("London", "Paris", "Tokyo");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        // Mock responses for each city
        WeatherResponse london = createWeatherResponse("London", 15.5);
        WeatherResponse paris = createWeatherResponse("Paris", 18.2);
        WeatherResponse tokyo = createWeatherResponse("Tokyo", 22.1);

        when(l1Cache.getIfPresent(contains("london"))).thenReturn(london);
        when(l1Cache.getIfPresent(contains("paris"))).thenReturn(paris);
        when(l1Cache.getIfPresent(contains("tokyo"))).thenReturn(tokyo);

        // When & Then
        StepVerifier.create(weatherService.getBulkWeather(request))
                .assertNext(response -> {
                    assertThat(response.getTotalRequested()).isEqualTo(3);
                    assertThat(response.getTotalSuccessful()).isEqualTo(3);
                    assertThat(response.getTotalFailed()).isEqualTo(0);
                    assertThat(response.getResults()).hasSize(3);
                    assertThat(response.getProcessingTimeMs()).isGreaterThanOrEqualTo(0);
                })
                .verifyComplete();
    }

    @Test
    void testGetBulkWeather_PartialFailure() {
        // Given
        List<String> cities = Arrays.asList("London", "InvalidCity", "Paris");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        WeatherResponse london = createWeatherResponse("London", 15.5);
        WeatherResponse paris = createWeatherResponse("Paris", 18.2);

        when(l1Cache.getIfPresent(contains("london"))).thenReturn(london);
        when(l1Cache.getIfPresent(contains("invalidcity"))).thenReturn(null);
        when(l1Cache.getIfPresent(contains("paris"))).thenReturn(paris);

        when(valueOperations.get(contains("invalidcity")))
                .thenReturn(Mono.error(new RuntimeException("City not found")));

        // When & Then
        StepVerifier.create(weatherService.getBulkWeather(request))
                .assertNext(response -> {
                    assertThat(response.getTotalRequested()).isEqualTo(3);
                    assertThat(response.getTotalSuccessful()).isEqualTo(2);
                    assertThat(response.getTotalFailed()).isEqualTo(1);
                    assertThat(response.getResults()).hasSize(2);
                    assertThat(response.getErrors()).containsKey("InvalidCity");
                })
                .verifyComplete();
    }

    @Test
    void testGetBulkWeather_EmptyList() {
        // Given
        BulkWeatherRequest request = new BulkWeatherRequest(Arrays.asList(), "metric");

        // When & Then
        StepVerifier.create(weatherService.getBulkWeather(request))
                .assertNext(response -> {
                    assertThat(response.getTotalRequested()).isEqualTo(0);
                    assertThat(response.getTotalSuccessful()).isEqualTo(0);
                    assertThat(response.getTotalFailed()).isEqualTo(0);
                    assertThat(response.getResults()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void testGetBulkWeather_ProcessingTimeRecorded() {
        // Given
        List<String> cities = Arrays.asList("London");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        WeatherResponse london = createWeatherResponse("London", 15.5);
        when(l1Cache.getIfPresent(anyString())).thenReturn(london);

        // When & Then
        StepVerifier.create(weatherService.getBulkWeather(request))
                .assertNext(response -> {
                    assertThat(response.getProcessingTimeMs()).isNotNull();
                    assertThat(response.getProcessingTimeMs()).isGreaterThanOrEqualTo(0);
                })
                .verifyComplete();
    }

    @Test
    void testGetBulkWeather_MetricsRecorded() {
        // Given
        List<String> cities = Arrays.asList("London", "Paris");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        WeatherResponse london = createWeatherResponse("London", 15.5);
        WeatherResponse paris = createWeatherResponse("Paris", 18.2);

        when(l1Cache.getIfPresent(contains("london"))).thenReturn(london);
        when(l1Cache.getIfPresent(contains("paris"))).thenReturn(paris);

        // When
        StepVerifier.create(weatherService.getBulkWeather(request))
                .expectNextCount(1)
                .verifyComplete();

        // Then
        assertThat(meterRegistry.counter("weather.bulk.requests", "total", "2").count())
                .isEqualTo(1.0);
    }

    private WeatherResponse createWeatherResponse(String cityName, double temp) {
        WeatherResponse response = new WeatherResponse();
        response.setName(cityName);
        response.setSource("L1 Cache");

        WeatherResponse.Main main = new WeatherResponse.Main();
        main.setTemp(temp);
        response.setMain(main);

        return response;
    }
}
