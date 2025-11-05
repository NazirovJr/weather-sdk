package com.weather.sdk.scheduler;

import com.weather.sdk.client.WeatherApiClient;
import com.weather.sdk.client.exception.WeatherApiException;
import com.weather.sdk.cache.WeatherCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Task for updating weather data for a specific city.
 * 
 * <p>This record implements Runnable and can be executed by a scheduler
 * to periodically update weather data in the cache.
 * 
 * @param cityName the city name to update
 * @param apiKey the API key for authentication
 * @param client the weather API client
 * @param cache the cache to store the updated data
 */
public record PollingTask(
    String cityName,
    String apiKey,
    WeatherApiClient client,
    WeatherCache cache
) implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(PollingTask.class);
    
    /**
     * Executes the polling task by fetching weather data and updating the cache.
     * 
     * <p>If the API call fails, the error is logged but does not throw an exception,
     * allowing other cities to continue updating.
     */
    @Override
    public void run() {
        try {
            logger.debug("Polling weather data for city: {}", cityName);
            var weather = client.fetchWeather(cityName, apiKey);
            cache.put(cityName, weather);
            logger.info("Successfully updated weather for city: {}", cityName);
        } catch (WeatherApiException e) {
            logger.warn("Failed to update weather for city {}: {} (status: {})", 
                cityName, e.getMessage(), e.getStatusCode(), e);
        } catch (Exception e) {
            logger.error("Unexpected error while updating weather for city {}: {}", 
                cityName, e.getMessage(), e);
        }
    }
}

