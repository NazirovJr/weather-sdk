package com.weather.sdk.cache;

import com.weather.sdk.model.WeatherData;
import java.util.Optional;

/**
 * Interface for weather data caching.
 * 
 * <p>Implementations should provide thread-safe caching with TTL support
 * and size limitations.
 */
public interface WeatherCache {
    /**
     * Stores weather data in the cache.
     * 
     * @param cityName the city name (cache key)
     * @param data the weather data to cache
     */
    void put(String cityName, WeatherData data);
    
    /**
     * Retrieves weather data from the cache.
     * 
     * <p>Returns empty Optional if:
     * <ul>
     *   <li>The city is not in the cache</li>
     *   <li>The cached data has expired (TTL exceeded)</li>
     * </ul>
     * 
     * @param cityName the city name (cache key)
     * @return Optional containing WeatherData if found and valid, empty otherwise
     */
    Optional<WeatherData> get(String cityName);
    
    /**
     * Clears all entries from the cache.
     */
    void clear();
    
    /**
     * Returns the current number of entries in the cache.
     * 
     * @return the number of cached entries
     */
    int size();
    
    /**
     * Checks if the cache contains valid data for the given city.
     * 
     * @param cityName the city name (cache key)
     * @return true if the cache contains valid data for the city
     */
    boolean contains(String cityName);
}

