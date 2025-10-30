package com.weather.scorelistweb.controller;

import com.weather.scorelistweb.dto.BulkWeatherRequest;
import com.weather.scorelistweb.dto.BulkWeatherResponse;
import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/v1/weather")
@RequiredArgsConstructor
@Validated
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping(value = "/current", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<WeatherResponse>> getCurrentWeather(
            @RequestParam @NotBlank String city,
            @RequestParam(required = false) String country,
            @RequestParam(defaultValue = "metric") String units) {

        log.info("Received request for current weather: city={}, country={}, units={}", city, country, units);

        WeatherRequest request = new WeatherRequest(city, country, units);

        return weatherService.getWeather(request)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build())
                .doOnSuccess(response -> log.info("Successfully returned weather for city: {}", city))
                .doOnError(error -> log.error("Error processing weather request for city: {}", city, error));
    }

    @PostMapping(value = "/current", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<WeatherResponse>> getCurrentWeatherPost(
            @Valid @RequestBody WeatherRequest request) {

        log.info("Received POST request for current weather: {}", request);

        return weatherService.getWeather(request)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/coordinates", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<WeatherResponse>> getWeatherByCoordinates(
            @RequestParam Double lat,
            @RequestParam Double lon,
            @RequestParam(defaultValue = "metric") String units) {

        log.info("Received request for weather by coordinates: lat={}, lon={}, units={}", lat, lon, units);

        return weatherService.getWeatherByCoordinates(lat, lon, units)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping(value = "/bulk", produces = MediaType.APPLICATION_JSON_VALUE, consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<BulkWeatherResponse>> getBulkWeather(
            @Valid @RequestBody BulkWeatherRequest request) {

        log.info("Received bulk weather request for {} cities", request.getCities().size());

        return weatherService.getBulkWeather(request)
                .map(ResponseEntity::ok)
                .doOnSuccess(response ->
                    log.info("Successfully processed bulk request: {} successful, {} failed",
                            response.getBody().getTotalSuccessful(),
                            response.getBody().getTotalFailed()));
    }

    @DeleteMapping(value = "/cache", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<String>> evictCache(
            @RequestParam @NotBlank String city,
            @RequestParam(defaultValue = "metric") String units) {

        log.info("Received cache eviction request for city: {}, units: {}", city, units);

        return weatherService.evictCache(city, units)
                .map(evicted -> evicted
                    ? ResponseEntity.ok("Cache evicted successfully")
                    : ResponseEntity.status(HttpStatus.NOT_FOUND).body("Cache entry not found"))
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Error evicting cache"));
    }

    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<String>> healthCheck() {
        return Mono.just(ResponseEntity.ok("{\"status\":\"UP\"}"));
    }
}
