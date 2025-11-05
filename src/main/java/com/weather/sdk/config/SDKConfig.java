package com.weather.sdk.config;

import com.weather.sdk.model.OperatingMode;
import java.time.Duration;

/**
 * Configuration for WeatherSDK instance.
 * 
 * <p>This record contains all configurable parameters for the SDK:
 * <ul>
 *   <li>API key for authentication</li>
 *   <li>Operating mode (ON_DEMAND or POLLING)</li>
 *   <li>Cache maximum size</li>
 *   <li>Cache TTL (Time To Live)</li>
 *   <li>Polling interval (for POLLING mode)</li>
 * </ul>
 * 
 * @param apiKey the OpenWeatherMap API key
 * @param mode the operating mode (ON_DEMAND or POLLING)
 * @param cacheMaxSize maximum number of cities in cache (default: 10)
 * @param cacheTtl time-to-live for cached data (default: 10 minutes)
 * @param pollingInterval polling interval for POLLING mode (default: 5 minutes)
 */
public record SDKConfig(
    String apiKey,
    OperatingMode mode,
    int cacheMaxSize,
    Duration cacheTtl,
    Duration pollingInterval
) {
    /**
     * Creates a default configuration for the SDK.
     * 
     * <p>Default values:
     * <ul>
     *   <li>Cache max size: 10 cities</li>
     *   <li>Cache TTL: 10 minutes</li>
     *   <li>Polling interval: 5 minutes</li>
     * </ul>
     * 
     * @param apiKey the API key
     * @param mode the operating mode
     * @return default SDK configuration
     */
    public static SDKConfig defaultConfig(String apiKey, OperatingMode mode) {
        return new SDKConfig(
            apiKey,
            mode,
            10, // MAX_SIZE from LRUWeatherCache
            Duration.ofMinutes(10), // TTL_MINUTES from LRUWeatherCache
            Duration.ofMinutes(5) // DEFAULT_POLLING_INTERVAL_MINUTES from PollingScheduler
        );
    }
    
    /**
     * Validates the configuration parameters.
     * 
     * @throws IllegalArgumentException if configuration is invalid
     */
    public SDKConfig {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Operating mode cannot be null");
        }
        if (cacheMaxSize <= 0) {
            throw new IllegalArgumentException("Cache max size must be positive");
        }
        if (cacheTtl == null || cacheTtl.isNegative() || cacheTtl.isZero()) {
            throw new IllegalArgumentException("Cache TTL must be positive");
        }
        if (pollingInterval == null || pollingInterval.isNegative() || pollingInterval.isZero()) {
            throw new IllegalArgumentException("Polling interval must be positive");
        }
    }
}

