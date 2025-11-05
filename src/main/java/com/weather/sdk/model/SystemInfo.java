package com.weather.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * System information including sunrise and sunset times.
 * 
 * @param sunrise Sunrise time as Unix timestamp (seconds since epoch)
 * @param sunset Sunset time as Unix timestamp (seconds since epoch)
 */
public record SystemInfo(
    @JsonProperty("sunrise") long sunrise,
    @JsonProperty("sunset") long sunset
) {
    /**
     * Validates that sunrise and sunset times are reasonable.
     * 
     * @return true if times are valid
     */
    public boolean isValid() {
        return sunrise > 0 && sunset > 0 && sunset > sunrise;
    }
    
    /**
     * Returns sunrise time as Instant.
     * 
     * @return sunrise Instant
     */
    public Instant getSunriseInstant() {
        return Instant.ofEpochSecond(sunrise);
    }
    
    /**
     * Returns sunset time as Instant.
     * 
     * @return sunset Instant
     */
    public Instant getSunsetInstant() {
        return Instant.ofEpochSecond(sunset);
    }
}

