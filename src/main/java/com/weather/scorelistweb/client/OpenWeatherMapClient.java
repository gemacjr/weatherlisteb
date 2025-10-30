package com.weather.scorelistweb.client;

import com.weather.scorelistweb.dto.WeatherResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
public class OpenWeatherMapClient {

    private final WebClient webClient;
    private final String apiKey;

    public OpenWeatherMapClient(
            WebClient.Builder webClientBuilder,
            @Value("${weather.api.base-url}") String baseUrl,
            @Value("${weather.api.key}") String apiKey) {
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .build();
        this.apiKey = apiKey;
    }

    @CircuitBreaker(name = "weatherApi", fallbackMethod = "getFallbackWeather")
    @RateLimiter(name = "weatherApi")
    public Mono<WeatherResponse> getCurrentWeather(String city, String units) {
        log.debug("Fetching weather for city: {} with units: {}", city, units);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/weather")
                        .queryParam("q", city)
                        .queryParam("appid", apiKey)
                        .queryParam("units", units)
                        .build())
                .retrieve()
                .bodyToMono(WeatherResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retryWhen(Retry.backoff(2, Duration.ofMillis(100))
                        .filter(throwable -> !(throwable instanceof WebClientResponseException.NotFound)))
                .doOnSuccess(response -> {
                    response.setCachedAt(Instant.now());
                    response.setSource("OpenWeatherMap");
                    log.debug("Successfully fetched weather for city: {}", city);
                })
                .doOnError(error -> log.error("Error fetching weather for city: {}", city, error));
    }

    @CircuitBreaker(name = "weatherApi", fallbackMethod = "getFallbackWeather")
    @RateLimiter(name = "weatherApi")
    public Mono<WeatherResponse> getCurrentWeatherByCoordinates(Double lat, Double lon, String units) {
        log.debug("Fetching weather for coordinates: lat={}, lon={} with units: {}", lat, lon, units);

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/weather")
                        .queryParam("lat", lat)
                        .queryParam("lon", lon)
                        .queryParam("appid", apiKey)
                        .queryParam("units", units)
                        .build())
                .retrieve()
                .bodyToMono(WeatherResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retryWhen(Retry.backoff(2, Duration.ofMillis(100)))
                .doOnSuccess(response -> {
                    response.setCachedAt(Instant.now());
                    response.setSource("OpenWeatherMap");
                })
                .doOnError(error -> log.error("Error fetching weather for coordinates: lat={}, lon={}", lat, lon, error));
    }

    private Mono<WeatherResponse> getFallbackWeather(String city, String units, Exception ex) {
        log.warn("Circuit breaker activated for city: {}. Using fallback. Error: {}", city, ex.getMessage());

        WeatherResponse fallbackResponse = new WeatherResponse();
        fallbackResponse.setName(city);
        fallbackResponse.setCachedAt(Instant.now());
        fallbackResponse.setSource("Fallback");
        fallbackResponse.setCod(503);

        return Mono.just(fallbackResponse);
    }

    private Mono<WeatherResponse> getFallbackWeather(Double lat, Double lon, String units, Exception ex) {
        log.warn("Circuit breaker activated for coordinates: lat={}, lon={}. Using fallback. Error: {}",
                lat, lon, ex.getMessage());

        WeatherResponse fallbackResponse = new WeatherResponse();
        fallbackResponse.setCachedAt(Instant.now());
        fallbackResponse.setSource("Fallback");
        fallbackResponse.setCod(503);

        WeatherResponse.Coordinates coord = new WeatherResponse.Coordinates();
        coord.setLat(lat);
        coord.setLon(lon);
        fallbackResponse.setCoord(coord);

        return Mono.just(fallbackResponse);
    }
}
