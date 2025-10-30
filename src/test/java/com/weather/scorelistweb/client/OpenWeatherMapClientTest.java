package com.weather.scorelistweb.client;

import com.weather.scorelistweb.dto.WeatherResponse;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class OpenWeatherMapClientTest {

    private MockWebServer mockWebServer;
    private OpenWeatherMapClient client;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        String baseUrl = mockWebServer.url("/").toString();
        WebClient.Builder webClientBuilder = WebClient.builder();

        client = new OpenWeatherMapClient(webClientBuilder, baseUrl, "test-api-key");
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void testGetCurrentWeather_Success() throws InterruptedException {
        // Given
        String jsonResponse = """
                {
                    "name": "London",
                    "main": {
                        "temp": 15.5,
                        "humidity": 72
                    },
                    "weather": [{
                        "main": "Clouds",
                        "description": "overcast clouds"
                    }]
                }
                """;

        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .setHeader("Content-Type", "application/json"));

        // When & Then
        StepVerifier.create(client.getCurrentWeather("London", "metric"))
                .assertNext(response -> {
                    assertThat(response.getName()).isEqualTo("London");
                    assertThat(response.getMain().getTemp()).isEqualTo(15.5);
                    assertThat(response.getMain().getHumidity()).isEqualTo(72);
                    assertThat(response.getSource()).isEqualTo("OpenWeatherMap");
                    assertThat(response.getCachedAt()).isNotNull();
                })
                .verifyComplete();

        // Verify request
        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        assertThat(recordedRequest.getPath()).contains("/weather");
        assertThat(recordedRequest.getPath()).contains("q=London");
        assertThat(recordedRequest.getPath()).contains("appid=test-api-key");
        assertThat(recordedRequest.getPath()).contains("units=metric");
    }

    @Test
    void testGetCurrentWeatherByCoordinates_Success() throws InterruptedException {
        // Given
        String jsonResponse = """
                {
                    "name": "London",
                    "coord": {
                        "lat": 51.5074,
                        "lon": -0.1278
                    },
                    "main": {
                        "temp": 15.5
                    }
                }
                """;

        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .setHeader("Content-Type", "application/json"));

        // When & Then
        StepVerifier.create(client.getCurrentWeatherByCoordinates(51.5074, -0.1278, "metric"))
                .assertNext(response -> {
                    assertThat(response.getName()).isEqualTo("London");
                    assertThat(response.getCoord().getLat()).isEqualTo(51.5074);
                    assertThat(response.getCoord().getLon()).isEqualTo(-0.1278);
                })
                .verifyComplete();

        // Verify request
        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        assertThat(recordedRequest.getPath()).contains("lat=51.5074");
        assertThat(recordedRequest.getPath()).contains("lon=-0.1278");
    }

    @Test
    void testGetCurrentWeather_NotFound() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(404)
                .setBody("{\"message\":\"city not found\"}"));

        // When & Then
        StepVerifier.create(client.getCurrentWeather("InvalidCity", "metric"))
                .expectError()
                .verify();
    }

    @Test
    void testGetCurrentWeather_Timeout() {
        // Given - Delay response beyond timeout
        mockWebServer.enqueue(new MockResponse()
                .setBody("{}")
                .setBodyDelay(6, java.util.concurrent.TimeUnit.SECONDS));

        // When & Then
        StepVerifier.create(client.getCurrentWeather("London", "metric"))
                .expectError()
                .verify(Duration.ofSeconds(10));
    }

    @Test
    void testGetCurrentWeather_ServerError() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error"));

        // When & Then
        StepVerifier.create(client.getCurrentWeather("London", "metric"))
                .expectError()
                .verify();
    }

    @Test
    void testGetCurrentWeather_MalformedJson() {
        // Given
        mockWebServer.enqueue(new MockResponse()
                .setBody("{ invalid json")
                .setHeader("Content-Type", "application/json"));

        // When & Then
        StepVerifier.create(client.getCurrentWeather("London", "metric"))
                .expectError()
                .verify();
    }
}
