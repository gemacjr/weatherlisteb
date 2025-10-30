package com.weather.scorelistweb.graphql;

import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dataloader.DataLoader;
import org.dataloader.DataLoaderFactory;
import org.dataloader.DataLoaderOptions;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherDataLoader {

    private final WeatherService weatherService;

    public DataLoader<WeatherRequest, WeatherResponse> createWeatherDataLoader() {
        log.info("Creating WeatherDataLoader for batching");

        // Configure DataLoader options for optimal batching
        DataLoaderOptions options = DataLoaderOptions.newOptions()
                .setBatchingEnabled(true)
                .setMaxBatchSize(50)  // Match our bulk request limit
                .setCachingEnabled(false);  // We have our own L1/L2 cache

        return DataLoaderFactory.newDataLoader(
                (List<WeatherRequest> requests) -> {
                    log.info("DataLoader batching {} weather requests", requests.size());

                    // Fetch all weather data in parallel using reactive streams
                    return Flux.fromIterable(requests)
                            .flatMap(request -> weatherService.getWeather(request)
                                    .onErrorResume(error -> {
                                        log.error("Error fetching weather for city: {}", request.getCity(), error);
                                        return Mono.empty();
                                    }))
                            .collectList()
                            .map(responses -> {
                                // Create a map for fast lookup
                                Map<String, WeatherResponse> responseMap = responses.stream()
                                        .filter(r -> r.getName() != null)
                                        .collect(Collectors.toMap(
                                                r -> r.getName().toLowerCase(),
                                                r -> r,
                                                (existing, replacement) -> existing));

                                // Return responses in the same order as requests
                                return requests.stream()
                                        .map(req -> responseMap.get(req.getCity().toLowerCase()))
                                        .collect(Collectors.toList());
                            })
                            .toFuture();
                },
                options
        );
    }

    public DataLoader<CoordinateRequest, WeatherResponse> createCoordinateDataLoader() {
        log.info("Creating CoordinateDataLoader for batching");

        DataLoaderOptions options = DataLoaderOptions.newOptions()
                .setBatchingEnabled(true)
                .setMaxBatchSize(50)
                .setCachingEnabled(false);

        return DataLoaderFactory.newDataLoader(
                (List<CoordinateRequest> requests) -> {
                    log.info("DataLoader batching {} coordinate weather requests", requests.size());

                    return Flux.fromIterable(requests)
                            .flatMap(request -> weatherService.getWeatherByCoordinates(
                                    request.getLat(), request.getLon(), request.getUnits())
                                    .onErrorResume(error -> {
                                        log.error("Error fetching weather for coordinates: {}, {}",
                                                request.getLat(), request.getLon(), error);
                                        return Mono.empty();
                                    }))
                            .collectList()
                            .map(responses -> {
                                // Create a map for fast lookup by coordinates
                                Map<String, WeatherResponse> responseMap = responses.stream()
                                        .filter(r -> r.getCoord() != null)
                                        .collect(Collectors.toMap(
                                                r -> r.getCoord().getLat() + ":" + r.getCoord().getLon(),
                                                r -> r,
                                                (existing, replacement) -> existing));

                                // Return responses in the same order as requests
                                return requests.stream()
                                        .map(req -> responseMap.get(req.getLat() + ":" + req.getLon()))
                                        .collect(Collectors.toList());
                            })
                            .toFuture();
                },
                options
        );
    }

    public static class CoordinateRequest {
        private final Double lat;
        private final Double lon;
        private final String units;

        public CoordinateRequest(Double lat, Double lon, String units) {
            this.lat = lat;
            this.lon = lon;
            this.units = units;
        }

        public Double getLat() {
            return lat;
        }

        public Double getLon() {
            return lon;
        }

        public String getUnits() {
            return units;
        }
    }
}
