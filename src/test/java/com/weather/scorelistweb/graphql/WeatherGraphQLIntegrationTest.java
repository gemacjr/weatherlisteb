package com.weather.scorelistweb.graphql;

import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.graphql.test.tester.GraphQlTester;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@GraphQlTest(WeatherGraphQLController.class)
class WeatherGraphQLIntegrationTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockBean
    private WeatherService weatherService;

    @MockBean
    private WeatherDataLoader weatherDataLoader;

    @Test
    void testSingleWeatherQuery_AllFields() {
        // Given
        WeatherResponse mockResponse = createCompleteWeatherResponse("London");
        when(weatherService.getWeather(any())).thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.document("""
                query {
                    weather(city: "London", units: "metric") {
                        name
                        main {
                            temp
                            humidity
                            pressure
                        }
                        wind {
                            speed
                            deg
                        }
                        source
                        cachedAt
                    }
                }
                """)
                .execute()
                .path("weather")
                .entity(WeatherResponse.class)
                .satisfies(response -> {
                    assertThat(response.getName()).isEqualTo("London");
                    assertThat(response.getMain().getTemp()).isEqualTo(15.5);
                    assertThat(response.getMain().getHumidity()).isEqualTo(72);
                    assertThat(response.getSource()).isEqualTo("L1 Cache");
                });
    }

    @Test
    void testSingleWeatherQuery_MinimalFields() {
        // Given
        WeatherResponse mockResponse = createCompleteWeatherResponse("Paris");
        when(weatherService.getWeather(any())).thenReturn(Mono.just(mockResponse));

        // When & Then - Request only name and temp
        graphQlTester.document("""
                query {
                    weather(city: "Paris", units: "metric") {
                        name
                        main { temp }
                    }
                }
                """)
                .execute()
                .path("weather.name").entity(String.class).isEqualTo("Paris")
                .path("weather.main.temp").entity(Double.class).isEqualTo(15.5);
    }

    @Test
    void testBatchWeatherQuery_MultipleSuccessful() {
        // Given
        WeatherResponse london = createCompleteWeatherResponse("London");
        WeatherResponse paris = createCompleteWeatherResponse("Paris");
        paris.setSource("L2 Cache");
        WeatherResponse tokyo = createCompleteWeatherResponse("Tokyo");
        tokyo.setSource("OpenWeatherMap");

        when(weatherService.getWeather(any()))
                .thenReturn(Mono.just(london))
                .thenReturn(Mono.just(paris))
                .thenReturn(Mono.just(tokyo));

        // When & Then
        graphQlTester.document("""
                query {
                    weatherBatch(cities: ["London", "Paris", "Tokyo"], units: "metric") {
                        name
                        main { temp }
                        source
                    }
                }
                """)
                .execute()
                .path("weatherBatch")
                .entityList(WeatherResponse.class)
                .satisfies(responses -> {
                    assertThat(responses).hasSize(3);
                    assertThat(responses.get(0).getName()).isEqualTo("London");
                    assertThat(responses.get(0).getSource()).isEqualTo("L1 Cache");
                    assertThat(responses.get(1).getName()).isEqualTo("Paris");
                    assertThat(responses.get(1).getSource()).isEqualTo("L2 Cache");
                    assertThat(responses.get(2).getName()).isEqualTo("Tokyo");
                    assertThat(responses.get(2).getSource()).isEqualTo("OpenWeatherMap");
                });
    }

    @Test
    void testBatchWeatherQuery_SingleCity() {
        // Given
        WeatherResponse mockResponse = createCompleteWeatherResponse("London");
        when(weatherService.getWeather(any())).thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.document("""
                query {
                    weatherBatch(cities: ["London"], units: "metric") {
                        name
                    }
                }
                """)
                .execute()
                .path("weatherBatch")
                .entityList(WeatherResponse.class)
                .hasSize(1);
    }

    @Test
    void testWeatherByCoordinates() {
        // Given
        WeatherResponse mockResponse = createCompleteWeatherResponse("London");
        mockResponse.setCoord(new WeatherResponse.Coordinates(-0.1278, 51.5074));

        when(weatherService.getWeatherByCoordinates(anyDouble(), anyDouble(), anyString()))
                .thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.document("""
                query {
                    weatherByCoordinates(lat: 51.5074, lon: -0.1278, units: "metric") {
                        name
                        coord {
                            lat
                            lon
                        }
                        main { temp }
                    }
                }
                """)
                .execute()
                .path("weatherByCoordinates")
                .entity(WeatherResponse.class)
                .satisfies(response -> {
                    assertThat(response.getName()).isEqualTo("London");
                    assertThat(response.getCoord().getLat()).isEqualTo(51.5074);
                    assertThat(response.getCoord().getLon()).isEqualTo(-0.1278);
                });
    }

    @Test
    void testBatchWeatherByCoordinates() {
        // Given
        WeatherResponse london = createCompleteWeatherResponse("London");
        london.setCoord(new WeatherResponse.Coordinates(-0.1278, 51.5074));
        WeatherResponse paris = createCompleteWeatherResponse("Paris");
        paris.setCoord(new WeatherResponse.Coordinates(2.3522, 48.8566));

        when(weatherService.getWeatherByCoordinates(anyDouble(), anyDouble(), anyString()))
                .thenReturn(Mono.just(london))
                .thenReturn(Mono.just(paris));

        // When & Then
        graphQlTester.document("""
                query {
                    weatherBatchByCoordinates(
                        coordinates: [
                            { lat: 51.5074, lon: -0.1278 },
                            { lat: 48.8566, lon: 2.3522 }
                        ],
                        units: "metric"
                    ) {
                        name
                        coord { lat lon }
                    }
                }
                """)
                .execute()
                .path("weatherBatchByCoordinates")
                .entityList(WeatherResponse.class)
                .satisfies(responses -> {
                    assertThat(responses).hasSize(2);
                    assertThat(responses.get(0).getName()).isEqualTo("London");
                    assertThat(responses.get(1).getName()).isEqualTo("Paris");
                });
    }

    @Test
    void testQueryWithVariables() {
        // Given
        WeatherResponse mockResponse = createCompleteWeatherResponse("Berlin");
        when(weatherService.getWeather(any())).thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.document("""
                query GetWeather($city: String!, $units: String) {
                    weather(city: $city, units: $units) {
                        name
                        main { temp }
                    }
                }
                """)
                .variable("city", "Berlin")
                .variable("units", "metric")
                .execute()
                .path("weather.name")
                .entity(String.class)
                .isEqualTo("Berlin");
    }

    @Test
    void testSchemaIntrospection_QueryType() {
        // When & Then
        graphQlTester.document("""
                {
                    __schema {
                        queryType {
                            name
                            fields {
                                name
                            }
                        }
                    }
                }
                """)
                .execute()
                .path("__schema.queryType.name").entity(String.class).isEqualTo("Query")
                .path("__schema.queryType.fields[*].name")
                .entityList(String.class)
                .contains("weather", "weatherBatch", "weatherByCoordinates", "weatherBatchByCoordinates");
    }

    @Test
    void testSchemaIntrospection_WeatherType() {
        // When & Then
        graphQlTester.document("""
                {
                    __type(name: "Weather") {
                        name
                        fields {
                            name
                            type {
                                name
                                kind
                            }
                        }
                    }
                }
                """)
                .execute()
                .path("__type.name").entity(String.class).isEqualTo("Weather")
                .path("__type.fields[*].name")
                .entityList(String.class)
                .contains("name", "main", "wind", "source", "cachedAt");
    }

    private WeatherResponse createCompleteWeatherResponse(String cityName) {
        WeatherResponse response = new WeatherResponse();
        response.setName(cityName);
        response.setSource("L1 Cache");
        response.setCachedAt(java.time.Instant.now());

        WeatherResponse.Main main = new WeatherResponse.Main();
        main.setTemp(15.5);
        main.setHumidity(72);
        main.setPressure(1013);
        response.setMain(main);

        WeatherResponse.Wind wind = new WeatherResponse.Wind();
        wind.setSpeed(5.2);
        wind.setDeg(230);
        response.setWind(wind);

        WeatherResponse.Clouds clouds = new WeatherResponse.Clouds();
        clouds.setAll(75);
        response.setClouds(clouds);

        return response;
    }
}
