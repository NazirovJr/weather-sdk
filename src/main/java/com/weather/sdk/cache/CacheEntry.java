package com.weather.sdk.cache;

import com.weather.sdk.model.WeatherData;
import java.time.Instant;

/**
 * Cache entry wrapper for weather data with timestamp.
 * 
 * <p>This record stores weather data along with the time it was cached,
 * allowing the cache to determine if the data is still valid based on TTL.
 * 
 * @param data the weather data
 * @param cachedAt the timestamp when the data was cached
 */
public record CacheEntry(
    WeatherData data,
    Instant cachedAt
) {
    /**
     * Checks if the cache entry has expired based on the specified TTL.
     * 
     * @param ttlMinutes time-to-live in minutes
     * @return true if the entry is expired, false otherwise
     */
    public boolean isExpired(long ttlMinutes) {
        if (ttlMinutes <= 0) {
            return true;
        }
        Instant expiryTime = cachedAt.plusSeconds(ttlMinutes * 60);
        return Instant.now().isAfter(expiryTime);
    }
    
    /**
     * Checks if the cache entry is still valid (not expired).
     * 
     * @param ttlMinutes time-to-live in minutes
     * @return true if the entry is valid, false if expired
     */
    public boolean isValid(long ttlMinutes) {
        return !isExpired(ttlMinutes);
    }
    
    /**
     * Returns the age of the cache entry in minutes.
     * 
     * @return age in minutes
     */
    public long getAgeMinutes() {
        return java.time.Duration.between(cachedAt, Instant.now()).toMinutes();
    }
    
    /**
     * Creates a new CacheEntry with the current timestamp.
     * 
     * @param data the weather data to cache
     * @return a new CacheEntry with current timestamp
     */
    public static CacheEntry of(WeatherData data) {
        return new CacheEntry(data, Instant.now());
    }
    
    /**
     * Creates a new CacheEntry with the specified timestamp.
     * 
     * @param data the weather data to cache
     * @param cachedAt the timestamp when cached
     * @return a new CacheEntry with the specified timestamp
     */
    public static CacheEntry of(WeatherData data, Instant cachedAt) {
        return new CacheEntry(data, cachedAt);
    }
}

