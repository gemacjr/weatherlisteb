package com.weather.scorelistweb;

import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * Factory class for creating test data objects
 */
public class TestDataFactory {

    public static WeatherResponse createWeatherResponse(String cityName) {
        return createWeatherResponse(cityName, 20.0, "L1 Cache");
    }

    public static WeatherResponse createWeatherResponse(String cityName, double temp) {
        return createWeatherResponse(cityName, temp, "L1 Cache");
    }

    public static WeatherResponse createWeatherResponse(String cityName, double temp, String source) {
        WeatherResponse response = new WeatherResponse();
        response.setName(cityName);
        response.setSource(source);
        response.setCachedAt(Instant.now());
        response.setCod(200);

        // Main weather data
        WeatherResponse.Main main = new WeatherResponse.Main();
        main.setTemp(temp);
        main.setFeelsLike(temp - 2.0);
        main.setTempMin(temp - 3.0);
        main.setTempMax(temp + 3.0);
        main.setHumidity(65);
        main.setPressure(1013);
        response.setMain(main);

        // Weather conditions
        WeatherResponse.Weather weather = new WeatherResponse.Weather();
        weather.setId(800);
        weather.setMain("Clear");
        weather.setDescription("clear sky");
        weather.setIcon("01d");
        response.setWeather(Arrays.asList(weather));

        // Wind
        WeatherResponse.Wind wind = new WeatherResponse.Wind();
        wind.setSpeed(3.5);
        wind.setDeg(180);
        response.setWind(wind);

        // Clouds
        WeatherResponse.Clouds clouds = new WeatherResponse.Clouds();
        clouds.setAll(0);
        response.setClouds(clouds);

        // Coordinates
        WeatherResponse.Coordinates coord = new WeatherResponse.Coordinates();
        coord.setLat(51.5074);
        coord.setLon(-0.1278);
        response.setCoord(coord);

        return response;
    }

    public static WeatherResponse createCompleteWeatherResponse(String cityName) {
        WeatherResponse response = createWeatherResponse(cityName, 15.5, "L1 Cache");

        // System info
        WeatherResponse.Sys sys = new WeatherResponse.Sys();
        sys.setCountry("GB");
        sys.setSunrise(1614581400L);
        sys.setSunset(1614622800L);
        response.setSys(sys);

        response.setVisibility(10000);
        response.setDt(System.currentTimeMillis() / 1000);
        response.setTimezone(0);

        return response;
    }

    public static WeatherRequest createWeatherRequest(String city) {
        return createWeatherRequest(city, "metric");
    }

    public static WeatherRequest createWeatherRequest(String city, String units) {
        return new WeatherRequest(city, null, units);
    }

    public static WeatherRequest createWeatherRequestWithCountry(String city, String country, String units) {
        return new WeatherRequest(city, country, units);
    }

    public static String createOpenWeatherMapJsonResponse(String cityName, double temp) {
        return String.format("""
                {
                    "coord": {"lon": -0.1257, "lat": 51.5085},
                    "weather": [
                        {
                            "id": 800,
                            "main": "Clear",
                            "description": "clear sky",
                            "icon": "01d"
                        }
                    ],
                    "base": "stations",
                    "main": {
                        "temp": %.1f,
                        "feels_like": %.1f,
                        "temp_min": %.1f,
                        "temp_max": %.1f,
                        "pressure": 1013,
                        "humidity": 65
                    },
                    "visibility": 10000,
                    "wind": {
                        "speed": 3.5,
                        "deg": 180
                    },
                    "clouds": {
                        "all": 0
                    },
                    "dt": %d,
                    "sys": {
                        "type": 2,
                        "id": 2019646,
                        "country": "GB",
                        "sunrise": 1614581400,
                        "sunset": 1614622800
                    },
                    "timezone": 0,
                    "id": 2643743,
                    "name": "%s",
                    "cod": 200
                }
                """, temp, temp - 2.0, temp - 3.0, temp + 3.0,
                System.currentTimeMillis() / 1000, cityName);
    }

    public static List<String> createCityList() {
        return Arrays.asList("London", "Paris", "Tokyo", "New York", "Sydney");
    }

    public static List<String> createLargeCityList(int count) {
        return Arrays.asList(new String[count]).stream()
                .map(i -> "City" + i)
                .toList();
    }
}
