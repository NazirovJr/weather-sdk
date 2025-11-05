package com.weather.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Temperature information.
 * 
 * @param temp Temperature in the units specified (default: Kelvin)
 * @param feelsLike Temperature that accounts for the human perception of weather
 */
public record Temperature(
    @JsonProperty("temp") double temp,
    @JsonProperty("feels_like") double feelsLike
) {
    /**
     * Validates that temperature values are reasonable.
     * 
     * @return true if temperature is within valid range (-100 to 100 Celsius)
     */
    public boolean isValid() {
        // Valid range: -100°C to 100°C (approximately 173K to 373K)
        return temp >= 173.0 && temp <= 373.0 && 
               feelsLike >= 173.0 && feelsLike <= 373.0;
    }
}

