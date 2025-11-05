package com.weather.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Wind information.
 * 
 * @param speed Wind speed in meters per second
 */
public record Wind(
    @JsonProperty("speed") double speed
) {
    /**
     * Validates that wind speed is reasonable.
     * 
     * @return true if wind speed is within valid range (0 to 200 m/s)
     */
    public boolean isValid() {
        return speed >= 0.0 && speed <= 200.0;
    }
    
    /**
     * Returns wind speed in kilometers per hour.
     * 
     * @return wind speed in km/h
     */
    public double getSpeedKmh() {
        return speed * 3.6;
    }
}

