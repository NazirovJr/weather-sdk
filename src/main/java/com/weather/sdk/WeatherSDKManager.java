package com.weather.sdk;

import com.weather.sdk.client.exception.WeatherApiException;
import com.weather.sdk.model.OperatingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Manager for WeatherSDK instances with singleton behavior per API key.
 * 
 * <p>This manager ensures that only one WeatherSDK instance exists per API key.
 * If an instance with the same API key already exists, it returns the existing
 * instance instead of creating a new one (unless the mode differs).
 * 
 * <p>Features:
 * <ul>
 *   <li>Singleton pattern per API key</li>
 *   <li>Thread-safe instance management</li>
 *   <li>Protection against duplicate instances</li>
 *   <li>Automatic cleanup on removal</li>
 * </ul>
 * 
 * <p>Example usage:
 * <pre>{@code
 * // Get or create instance
 * WeatherSDK sdk1 = WeatherSDKManager.getInstance("api-key-1", OperatingMode.ON_DEMAND);
 * 
 * // Get existing instance (same API key)
 * WeatherSDK sdk2 = WeatherSDKManager.getInstance("api-key-1", OperatingMode.ON_DEMAND);
 * // sdk1 == sdk2 (same instance)
 * 
 * // Different API key - new instance
 * WeatherSDK sdk3 = WeatherSDKManager.getInstance("api-key-2", OperatingMode.POLLING);
 * // sdk3 is a different instance
 * 
 * // Remove instance
 * WeatherSDKManager.removeInstance("api-key-1");
 * }</pre>
 */
public final class WeatherSDKManager {
    private static final Logger logger = LoggerFactory.getLogger(WeatherSDKManager.class);
    
    /**
     * Map storing SDK instances by API key.
     * Uses ConcurrentHashMap for thread-safe operations.
     */
    private static final Map<String, WeatherSDK> instances = new ConcurrentHashMap<>();
    
    /**
     * Read-write lock for synchronizing access to the instances map.
     * Read locks for checking existence, write locks for creating/removing.
     */
    private static final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class with only static methods.
     */
    private WeatherSDKManager() {
        throw new UnsupportedOperationException("WeatherSDKManager is a utility class");
    }
    
    /**
     * Gets or creates a WeatherSDK instance for the given API key and mode.
     * 
     * <p>If an instance with the same API key already exists:
     * <ul>
     *   <li>If the mode matches, returns the existing instance</li>
     *   <li>If the mode differs, throws WeatherApiException (409 Conflict)</li>
     * </ul>
     * 
     * <p>If no instance exists, creates a new one and stores it.
     * 
     * <p>This method uses double-check locking pattern for thread-safety
     * and efficient concurrent access.
     * 
     * @param apiKey the API key
     * @param mode the operating mode
     * @return WeatherSDK instance (existing or newly created)
     * @throws WeatherApiException if an instance with different mode exists (409)
     * @throws IllegalArgumentException if apiKey is null or empty
     */
    public static WeatherSDK getInstance(String apiKey, OperatingMode mode) 
            throws WeatherApiException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Operating mode cannot be null");
        }
        
        // First check: read lock for fast path
        lock.readLock().lock();
        try {
            WeatherSDK existing = instances.get(apiKey);
            if (existing != null) {
                // Check if mode matches
                if (existing.getMode() != mode) {
                    throw new WeatherApiException(
                        "SDK instance with API key already exists with different mode: " 
                        + existing.getMode() + " (requested: " + mode + ")",
                        409 // Conflict
                    );
                }
                logger.debug("Returning existing SDK instance for API key (mode: {})", mode);
                return existing;
            }
        } finally {
            lock.readLock().unlock();
        }
        
        // Second check: write lock for creation (double-check locking)
        lock.writeLock().lock();
        try {
            // Double-check after acquiring write lock
            WeatherSDK existing = instances.get(apiKey);
            if (existing != null) {
                if (existing.getMode() != mode) {
                    throw new WeatherApiException(
                        "SDK instance with API key already exists with different mode: " 
                        + existing.getMode() + " (requested: " + mode + ")",
                        409
                    );
                }
                logger.debug("Returning existing SDK instance (double-check)");
                return existing;
            }
            
            // Create new instance
            WeatherSDK newInstance = new WeatherSDK(apiKey, mode);
            instances.put(apiKey, newInstance);
            logger.info("Created new SDK instance for API key in {} mode (total instances: {})", 
                mode, instances.size());
            return newInstance;
            
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Removes and shuts down the SDK instance for the given API key.
     * 
     * <p>This method:
     * <ol>
     *   <li>Removes the instance from the map</li>
     *   <li>Calls shutdown() on the instance to clean up resources</li>
     * </ol>
     * 
     * <p>If no instance exists for the given API key, this method does nothing.
     * 
     * @param apiKey the API key of the instance to remove
     */
    public static void removeInstance(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return;
        }
        
        lock.writeLock().lock();
        try {
            WeatherSDK instance = instances.remove(apiKey);
            if (instance != null) {
                instance.shutdown();
                logger.info("Removed and shut down SDK instance for API key (remaining instances: {})", 
                    instances.size());
            } else {
                logger.debug("No SDK instance found for API key to remove");
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Checks if an SDK instance exists for the given API key.
     * 
     * @param apiKey the API key to check
     * @return true if an instance exists, false otherwise
     */
    public static boolean hasInstance(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return false;
        }
        
        lock.readLock().lock();
        try {
            return instances.containsKey(apiKey);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Returns the current number of SDK instances.
     * 
     * @return the number of active SDK instances
     */
    public static int getInstanceCount() {
        lock.readLock().lock();
        try {
            return instances.size();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Clears all SDK instances and shuts them down.
     * 
     * <p><b>Warning:</b> This method is primarily for testing purposes.
     * In production, prefer removing instances individually using removeInstance().
     * 
     * <p>This method:
     * <ol>
     *   <li>Shuts down all instances</li>
     *   <li>Clears the instances map</li>
     * </ol>
     */
    public static void clearAll() {
        lock.writeLock().lock();
        try {
            int count = instances.size();
            instances.values().forEach(WeatherSDK::shutdown);
            instances.clear();
            logger.info("Cleared all {} SDK instances", count);
        } finally {
            lock.writeLock().unlock();
        }
    }
}

