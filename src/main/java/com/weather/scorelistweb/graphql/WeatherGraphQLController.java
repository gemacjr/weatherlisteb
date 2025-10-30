package com.weather.scorelistweb.graphql;

import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import graphql.schema.DataFetchingEnvironment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequiredArgsConstructor
public class WeatherGraphQLController {

    private final WeatherService weatherService;
    private final WeatherDataLoader weatherDataLoader;

    /**
     * Single weather query
     */
    @QueryMapping
    public Mono<WeatherResponse> weather(@Argument String city, @Argument String units) {
        log.info("GraphQL query: weather(city={}, units={})", city, units);
        WeatherRequest request = new WeatherRequest(city, null, units);
        return weatherService.getWeather(request);
    }

    /**
     * Batch weather query - fetches multiple cities efficiently
     * This uses DataLoader for automatic batching
     */
    @QueryMapping
    public Mono<List<WeatherResponse>> weatherBatch(@Argument List<String> cities, @Argument String units) {
        log.info("GraphQL batch query: weatherBatch(cities={}, units={})", cities.size(), units);

        // Use reactive streams to fetch all in parallel
        return Flux.fromIterable(cities)
                .flatMap(city -> {
                    WeatherRequest request = new WeatherRequest(city, null, units);
                    return weatherService.getWeather(request)
                            .onErrorResume(error -> {
                                log.error("Error in batch query for city: {}", city, error);
                                return Mono.empty();
                            });
                })
                .collectList();
    }

    /**
     * Weather by coordinates query
     */
    @QueryMapping
    public Mono<WeatherResponse> weatherByCoordinates(
            @Argument Double lat,
            @Argument Double lon,
            @Argument String units) {
        log.info("GraphQL query: weatherByCoordinates(lat={}, lon={}, units={})", lat, lon, units);
        return weatherService.getWeatherByCoordinates(lat, lon, units);
    }

    /**
     * Batch weather by coordinates query
     */
    @QueryMapping
    public Mono<List<WeatherResponse>> weatherBatchByCoordinates(
            @Argument List<Map<String, Object>> coordinates,
            @Argument String units) {
        log.info("GraphQL batch query: weatherBatchByCoordinates(coordinates={}, units={})",
                coordinates.size(), units);

        return Flux.fromIterable(coordinates)
                .flatMap(coord -> {
                    Double lat = ((Number) coord.get("lat")).doubleValue();
                    Double lon = ((Number) coord.get("lon")).doubleValue();
                    return weatherService.getWeatherByCoordinates(lat, lon, units)
                            .onErrorResume(error -> {
                                log.error("Error in batch query for coordinates: {}, {}", lat, lon, error);
                                return Mono.empty();
                            });
                })
                .collectList();
    }
}
