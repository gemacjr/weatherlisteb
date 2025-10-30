package com.weather.scorelistweb.graphql;

import com.weather.scorelistweb.dto.WeatherResponse;
import com.weather.scorelistweb.service.WeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.graphql.test.tester.GraphQlTester;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@GraphQlTest(WeatherGraphQLController.class)
class WeatherGraphQLControllerTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockBean
    private WeatherService weatherService;

    @MockBean
    private WeatherDataLoader weatherDataLoader;

    @Test
    void testSingleWeatherQuery() {
        // Given
        WeatherResponse mockResponse = new WeatherResponse();
        mockResponse.setName("London");
        mockResponse.setSource("L1 Cache");

        WeatherResponse.Main main = new WeatherResponse.Main();
        main.setTemp(20.5);
        main.setHumidity(65);
        mockResponse.setMain(main);

        when(weatherService.getWeather(any())).thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.documentName("weather-query")
                .variable("city", "London")
                .variable("units", "metric")
                .execute()
                .path("weather")
                .entity(WeatherResponse.class)
                .satisfies(response -> {
                    assertThat(response.getName()).isEqualTo("London");
                    assertThat(response.getSource()).isEqualTo("L1 Cache");
                    assertThat(response.getMain().getTemp()).isEqualTo(20.5);
                });
    }

    @Test
    void testBatchWeatherQuery() {
        // Given
        WeatherResponse london = new WeatherResponse();
        london.setName("London");
        london.setSource("L1 Cache");

        WeatherResponse paris = new WeatherResponse();
        paris.setName("Paris");
        paris.setSource("L2 Cache");

        when(weatherService.getWeather(argThat(req -> req.getCity().equals("London"))))
                .thenReturn(Mono.just(london));
        when(weatherService.getWeather(argThat(req -> req.getCity().equals("Paris"))))
                .thenReturn(Mono.just(paris));

        // When & Then
        graphQlTester.document("""
                query($cities: [String!]!, $units: String) {
                    weatherBatch(cities: $cities, units: $units) {
                        name
                        source
                    }
                }
                """)
                .variable("cities", new String[]{"London", "Paris"})
                .variable("units", "metric")
                .execute()
                .path("weatherBatch")
                .entityList(WeatherResponse.class)
                .satisfies(responses -> {
                    assertThat(responses).hasSize(2);
                    assertThat(responses.get(0).getName()).isEqualTo("London");
                    assertThat(responses.get(1).getName()).isEqualTo("Paris");
                });
    }

    @Test
    void testWeatherByCoordinatesQuery() {
        // Given
        WeatherResponse mockResponse = new WeatherResponse();
        mockResponse.setName("London");

        WeatherResponse.Coordinates coord = new WeatherResponse.Coordinates();
        coord.setLat(51.5074);
        coord.setLon(-0.1278);
        mockResponse.setCoord(coord);

        when(weatherService.getWeatherByCoordinates(eq(51.5074), eq(-0.1278), anyString()))
                .thenReturn(Mono.just(mockResponse));

        // When & Then
        graphQlTester.document("""
                query($lat: Float!, $lon: Float!, $units: String) {
                    weatherByCoordinates(lat: $lat, lon: $lon, units: $units) {
                        name
                        coord {
                            lat
                            lon
                        }
                    }
                }
                """)
                .variable("lat", 51.5074)
                .variable("lon", -0.1278)
                .variable("units", "metric")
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
    void testGraphQLSchemaIntrospection() {
        // Test that the schema is properly loaded
        graphQlTester.document("""
                {
                    __schema {
                        queryType {
                            name
                        }
                    }
                }
                """)
                .execute()
                .path("__schema.queryType.name")
                .entity(String.class)
                .isEqualTo("Query");
    }
}
