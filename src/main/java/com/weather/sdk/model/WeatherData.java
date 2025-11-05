package com.weather.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Complete weather data for a location.
 * 
 * <p>This record represents the weather information structure as specified in the requirements.
 * It contains all weather-related data including temperature, conditions, wind, and system information.
 * 
 * @param weather Weather condition information
 * @param temperature Temperature data
 * @param visibility Visibility in meters
 * @param wind Wind information
 * @param datetime Current time as Unix timestamp (seconds since epoch)
 * @param sys System information (sunrise, sunset)
 * @param timezone Timezone offset in seconds from UTC
 * @param name City name
 */
public record WeatherData(
    @JsonProperty("weather") WeatherInfo weather,
    @JsonProperty("temperature") Temperature temperature,
    @JsonProperty("visibility") int visibility,
    @JsonProperty("wind") Wind wind,
    @JsonProperty("datetime") long datetime,
    @JsonProperty("sys") SystemInfo sys,
    @JsonProperty("timezone") int timezone,
    @JsonProperty("name") String name
) {
    /**
     * Returns the datetime as an Instant.
     * 
     * @return datetime as Instant
     */
    public Instant getDateTimeAsInstant() {
        return Instant.ofEpochSecond(datetime);
    }
    
    /**
     * Validates that the weather data is complete and valid.
     * 
     * @return true if all required fields are present and valid
     */
    public boolean isValid() {
        return weather != null && weather.isValid() &&
               temperature != null && temperature.isValid() &&
               wind != null && wind.isValid() &&
               sys != null && sys.isValid() &&
               name != null && !name.isBlank() &&
               datetime > 0 &&
               visibility >= 0;
    }
    
    /**
     * Returns the timezone offset as a duration string.
     * 
     * @return timezone offset as string (e.g., "+01:00")
     */
    public String getTimezoneOffset() {
        int hours = timezone / 3600;
        int minutes = Math.abs((timezone % 3600) / 60);
        return String.format("%+03d:%02d", hours, minutes);
    }
}

