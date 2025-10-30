package com.weather.scorelistweb.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeatherRequest {

    @NotBlank(message = "City name is required")
    private String city;

    private String country;

    private String units = "metric"; // metric, imperial, standard
}
