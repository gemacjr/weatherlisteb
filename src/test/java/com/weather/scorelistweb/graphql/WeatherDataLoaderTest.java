package com.weather.scorelistweb.graphql;

import com.weather.scorelistweb.TestDataFactory;
import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import org.dataloader.DataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherDataLoaderTest {

    @Mock
    private WeatherService weatherService;

    private WeatherDataLoader weatherDataLoader;

    @BeforeEach
    void setUp() {
        weatherDataLoader = new WeatherDataLoader(weatherService);
    }

    @Test
    void testCreateWeatherDataLoader() {
        // When
        DataLoader<WeatherRequest, WeatherResponse> dataLoader =
                weatherDataLoader.createWeatherDataLoader();

        // Then
        assertThat(dataLoader).isNotNull();
    }

    @Test
    void testWeatherDataLoader_BatchesRequests() throws ExecutionException, InterruptedException {
        // Given
        DataLoader<WeatherRequest, WeatherResponse> dataLoader =
                weatherDataLoader.createWeatherDataLoader();

        WeatherRequest req1 = TestDataFactory.createWeatherRequest("London");
        WeatherRequest req2 = TestDataFactory.createWeatherRequest("Paris");
        WeatherRequest req3 = TestDataFactory.createWeatherRequest("Tokyo");

        WeatherResponse resp1 = TestDataFactory.createWeatherResponse("London");
        WeatherResponse resp2 = TestDataFactory.createWeatherResponse("Paris");
        WeatherResponse resp3 = TestDataFactory.createWeatherResponse("Tokyo");

        when(weatherService.getWeather(any(WeatherRequest.class)))
                .thenReturn(Mono.just(resp1))
                .thenReturn(Mono.just(resp2))
                .thenReturn(Mono.just(resp3));

        // When - Load multiple items
        CompletableFuture<WeatherResponse> future1 = dataLoader.load(req1);
        CompletableFuture<WeatherResponse> future2 = dataLoader.load(req2);
        CompletableFuture<WeatherResponse> future3 = dataLoader.load(req3);

        // Dispatch batched requests
        dataLoader.dispatch();

        // Then
        WeatherResponse result1 = future1.get();
        WeatherResponse result2 = future2.get();
        WeatherResponse result3 = future3.get();

        assertThat(result1.getName()).isEqualTo("London");
        assertThat(result2.getName()).isEqualTo("Paris");
        assertThat(result3.getName()).isEqualTo("Tokyo");

        // Verify batching - all 3 requests should be processed
        verify(weatherService, times(3)).getWeather(any(WeatherRequest.class));
    }

    @Test
    void testWeatherDataLoader_HandlesErrors() throws ExecutionException, InterruptedException {
        // Given
        DataLoader<WeatherRequest, WeatherResponse> dataLoader =
                weatherDataLoader.createWeatherDataLoader();

        WeatherRequest req1 = TestDataFactory.createWeatherRequest("London");
        WeatherRequest req2 = TestDataFactory.createWeatherRequest("InvalidCity");

        WeatherResponse resp1 = TestDataFactory.createWeatherResponse("London");

        when(weatherService.getWeather(any(WeatherRequest.class)))
                .thenAnswer(invocation -> {
                    WeatherRequest req = invocation.getArgument(0);
                    if (req.getCity().equals("InvalidCity")) {
                        return Mono.error(new RuntimeException("City not found"));
                    }
                    return Mono.just(resp1);
                });

        // When
        CompletableFuture<WeatherResponse> future1 = dataLoader.load(req1);
        CompletableFuture<WeatherResponse> future2 = dataLoader.load(req2);

        dataLoader.dispatch();

        // Then
        WeatherResponse result1 = future1.get();
        assertThat(result1.getName()).isEqualTo("London");

        // Invalid city should return null (error handled gracefully)
        WeatherResponse result2 = future2.get();
        assertThat(result2).isNull();
    }

    @Test
    void testCreateCoordinateDataLoader() {
        // When
        DataLoader<WeatherDataLoader.CoordinateRequest, WeatherResponse> dataLoader =
                weatherDataLoader.createCoordinateDataLoader();

        // Then
        assertThat(dataLoader).isNotNull();
    }

    @Test
    void testCoordinateDataLoader_BatchesRequests() throws ExecutionException, InterruptedException {
        // Given
        DataLoader<WeatherDataLoader.CoordinateRequest, WeatherResponse> dataLoader =
                weatherDataLoader.createCoordinateDataLoader();

        WeatherDataLoader.CoordinateRequest coord1 =
                new WeatherDataLoader.CoordinateRequest(51.5074, -0.1278, "metric");
        WeatherDataLoader.CoordinateRequest coord2 =
                new WeatherDataLoader.CoordinateRequest(48.8566, 2.3522, "metric");

        WeatherResponse resp1 = TestDataFactory.createWeatherResponse("London");
        WeatherResponse resp2 = TestDataFactory.createWeatherResponse("Paris");

        when(weatherService.getWeatherByCoordinates(51.5074, -0.1278, "metric"))
                .thenReturn(Mono.just(resp1));
        when(weatherService.getWeatherByCoordinates(48.8566, 2.3522, "metric"))
                .thenReturn(Mono.just(resp2));

        // When
        CompletableFuture<WeatherResponse> future1 = dataLoader.load(coord1);
        CompletableFuture<WeatherResponse> future2 = dataLoader.load(coord2);

        dataLoader.dispatch();

        // Then
        WeatherResponse result1 = future1.get();
        WeatherResponse result2 = future2.get();

        assertThat(result1.getName()).isEqualTo("London");
        assertThat(result2.getName()).isEqualTo("Paris");

        verify(weatherService, times(1)).getWeatherByCoordinates(51.5074, -0.1278, "metric");
        verify(weatherService, times(1)).getWeatherByCoordinates(48.8566, 2.3522, "metric");
    }

    @Test
    void testCoordinateRequest() {
        // Given
        WeatherDataLoader.CoordinateRequest request =
                new WeatherDataLoader.CoordinateRequest(51.5074, -0.1278, "metric");

        // Then
        assertThat(request.getLat()).isEqualTo(51.5074);
        assertThat(request.getLon()).isEqualTo(-0.1278);
        assertThat(request.getUnits()).isEqualTo("metric");
    }
}
