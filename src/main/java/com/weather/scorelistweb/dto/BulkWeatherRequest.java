package com.weather.scorelistweb.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkWeatherRequest {

    @NotEmpty(message = "Cities list cannot be empty")
    @Size(max = 50, message = "Maximum 50 cities allowed per request")
    private List<String> cities;

    private String units = "metric";
}
