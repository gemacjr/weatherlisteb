package com.weather.scorelistweb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkWeatherResponse {

    private List<WeatherResponse> results;
    private Map<String, String> errors;
    private Integer totalRequested;
    private Integer totalSuccessful;
    private Integer totalFailed;
    private Long processingTimeMs;
}
