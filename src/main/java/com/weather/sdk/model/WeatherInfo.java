package com.weather.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Weather condition information.
 * 
 * @param main Main weather condition (e.g., "Clouds", "Clear", "Rain")
 * @param description Detailed weather description (e.g., "scattered clouds")
 */
public record WeatherInfo(
    @JsonProperty("main") String main,
    @JsonProperty("description") String description
) {
    /**
     * Validates that weather info is not null or empty.
     * 
     * @return true if weather info is valid
     */
    public boolean isValid() {
        return main != null && !main.isBlank() &&
               description != null && !description.isBlank();
    }
}

