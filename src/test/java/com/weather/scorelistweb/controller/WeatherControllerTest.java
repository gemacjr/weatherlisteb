package com.weather.scorelistweb.controller;

import com.weather.scorelistweb.dto.BulkWeatherRequest;
import com.weather.scorelistweb.dto.BulkWeatherResponse;
import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@WebFluxTest(WeatherController.class)
class WeatherControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private WeatherService weatherService;

    @Test
    void testGetCurrentWeather_Success() {
        // Given
        WeatherResponse mockResponse = createMockWeatherResponse("London", 15.5);
        when(weatherService.getWeather(any(WeatherRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        // When & Then
        webTestClient.get()
                .uri("/api/v1/weather/current?city=London&units=metric")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.name").isEqualTo("London")
                .jsonPath("$.main.temp").isEqualTo(15.5)
                .jsonPath("$.source").isEqualTo("L1 Cache");
    }

    @Test
    void testGetCurrentWeather_MissingCityParameter() {
        // When & Then
        webTestClient.get()
                .uri("/api/v1/weather/current?units=metric")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void testGetCurrentWeatherPost_Success() {
        // Given
        WeatherResponse mockResponse = createMockWeatherResponse("Paris", 18.2);
        when(weatherService.getWeather(any(WeatherRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        WeatherRequest request = new WeatherRequest("Paris", "FR", "metric");

        // When & Then
        webTestClient.post()
                .uri("/api/v1/weather/current")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Paris")
                .jsonPath("$.main.temp").isEqualTo(18.2);
    }

    @Test
    void testGetCurrentWeatherPost_InvalidRequest() {
        // Given - missing required city field
        String invalidJson = "{\"units\":\"metric\"}";

        // When & Then
        webTestClient.post()
                .uri("/api/v1/weather/current")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidJson)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void testGetWeatherByCoordinates_Success() {
        // Given
        WeatherResponse mockResponse = createMockWeatherResponse("London", 15.5);
        mockResponse.setCoord(new WeatherResponse.Coordinates(51.5074, -0.1278));

        when(weatherService.getWeatherByCoordinates(51.5074, -0.1278, "metric"))
                .thenReturn(Mono.just(mockResponse));

        // When & Then
        webTestClient.get()
                .uri("/api/v1/weather/coordinates?lat=51.5074&lon=-0.1278&units=metric")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("London")
                .jsonPath("$.coord.lat").isEqualTo(51.5074)
                .jsonPath("$.coord.lon").isEqualTo(-0.1278);
    }

    @Test
    void testGetBulkWeather_Success() {
        // Given
        List<String> cities = Arrays.asList("London", "Paris", "Tokyo");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        BulkWeatherResponse mockResponse = new BulkWeatherResponse();
        mockResponse.setTotalRequested(3);
        mockResponse.setTotalSuccessful(3);
        mockResponse.setTotalFailed(0);
        mockResponse.setProcessingTimeMs(150L);
        mockResponse.setResults(Arrays.asList(
                createMockWeatherResponse("London", 15.5),
                createMockWeatherResponse("Paris", 18.2),
                createMockWeatherResponse("Tokyo", 22.1)
        ));
        mockResponse.setErrors(Collections.emptyMap());

        when(weatherService.getBulkWeather(any(BulkWeatherRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        // When & Then
        webTestClient.post()
                .uri("/api/v1/weather/bulk")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalRequested").isEqualTo(3)
                .jsonPath("$.totalSuccessful").isEqualTo(3)
                .jsonPath("$.totalFailed").isEqualTo(0)
                .jsonPath("$.results.length()").isEqualTo(3);
    }

    @Test
    void testGetBulkWeather_EmptyCitiesList() {
        // Given - empty cities list
        BulkWeatherRequest request = new BulkWeatherRequest(Collections.emptyList(), "metric");

        // When & Then
        webTestClient.post()
                .uri("/api/v1/weather/bulk")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void testGetBulkWeather_TooManyCities() {
        // Given - more than 50 cities
        List<String> cities = Collections.nCopies(51, "City");
        BulkWeatherRequest request = new BulkWeatherRequest(cities, "metric");

        // When & Then
        webTestClient.post()
                .uri("/api/v1/weather/bulk")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void testEvictCache_Success() {
        // Given
        when(weatherService.evictCache("London", "metric"))
                .thenReturn(Mono.just(true));

        // When & Then
        webTestClient.delete()
                .uri("/api/v1/weather/cache?city=London&units=metric")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("Cache evicted successfully");
    }

    @Test
    void testEvictCache_NotFound() {
        // Given
        when(weatherService.evictCache("NonExistent", "metric"))
                .thenReturn(Mono.just(false));

        // When & Then
        webTestClient.delete()
                .uri("/api/v1/weather/cache?city=NonExistent&units=metric")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class)
                .isEqualTo("Cache entry not found");
    }

    @Test
    void testHealthCheck() {
        // When & Then
        webTestClient.get()
                .uri("/api/v1/weather/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    private WeatherResponse createMockWeatherResponse(String cityName, double temp) {
        WeatherResponse response = new WeatherResponse();
        response.setName(cityName);
        response.setSource("L1 Cache");

        WeatherResponse.Main main = new WeatherResponse.Main();
        main.setTemp(temp);
        response.setMain(main);

        return response;
    }
}
