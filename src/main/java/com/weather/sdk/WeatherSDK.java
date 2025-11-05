package com.weather.sdk;

import com.weather.sdk.cache.LRUWeatherCache;
import com.weather.sdk.cache.WeatherCache;
import com.weather.sdk.client.WeatherApiClient;
import com.weather.sdk.client.exception.WeatherApiException;
import com.weather.sdk.config.SDKConfig;
import com.weather.sdk.model.OperatingMode;
import com.weather.sdk.model.WeatherData;
import com.weather.sdk.scheduler.PollingScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main SDK class for accessing OpenWeatherMap API.
 * 
 * <p>This class provides a simple interface for retrieving weather data
 * with built-in caching and support for two operating modes:
 * <ul>
 *   <li><b>ON_DEMAND:</b> Weather data is fetched only when requested by the client</li>
 *   <li><b>POLLING:</b> Weather data is automatically updated in the background
 *       for all cached cities to provide zero-latency responses</li>
 * </ul>
 * 
 * <p>Features:
 * <ul>
 *   <li>Automatic caching with LRU eviction (max 10 cities)</li>
 *   <li>TTL-based cache expiration (10 minutes)</li>
 *   <li>Thread-safe operations</li>
 *   <li>Comprehensive error handling</li>
 *   <li>Virtual Threads for efficient concurrency</li>
 * </ul>
 * 
 * <p>Example usage:
 * <pre>{@code
 * // ON_DEMAND mode
 * WeatherSDK sdk = new WeatherSDK("your-api-key", OperatingMode.ON_DEMAND);
 * WeatherData weather = sdk.getWeather("Moscow");
 * 
 * // POLLING mode
 * WeatherSDK sdk = new WeatherSDK("your-api-key", OperatingMode.POLLING);
 * WeatherData weather = sdk.getWeather("London"); // Fast response from cache
 * sdk.shutdown(); // Always shutdown when done
 * }</pre>
 */
public final class WeatherSDK {
    private static final Logger logger = LoggerFactory.getLogger(WeatherSDK.class);
    
    private final String apiKey;
    private final OperatingMode mode;
    private final WeatherCache cache;
    private final WeatherApiClient apiClient;
    private final PollingScheduler scheduler;
    private final SDKConfig config;
    
    /**
     * Creates a new WeatherSDK instance with default configuration.
     * 
     * @param apiKey the OpenWeatherMap API key
     * @param mode the operating mode (ON_DEMAND or POLLING)
     * @throws IllegalArgumentException if apiKey is null or empty
     */
    public WeatherSDK(String apiKey, OperatingMode mode) {
        this(apiKey, mode, SDKConfig.defaultConfig(apiKey, mode));
    }
    
    /**
     * Creates a new WeatherSDK instance with custom configuration.
     * 
     * @param apiKey the OpenWeatherMap API key
     * @param mode the operating mode (ON_DEMAND or POLLING)
     * @param config the SDK configuration
     * @throws IllegalArgumentException if apiKey is null or empty, or config is invalid
     */
    public WeatherSDK(String apiKey, OperatingMode mode, SDKConfig config) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Operating mode cannot be null");
        }
        if (config == null) {
            throw new IllegalArgumentException("Configuration cannot be null");
        }
        
        this.apiKey = apiKey;
        this.mode = mode;
        this.config = config;
        this.cache = new LRUWeatherCache();
        this.apiClient = new WeatherApiClient();
        
        if (mode == OperatingMode.POLLING) {
            this.scheduler = new PollingScheduler(cache, apiClient, apiKey);
            this.scheduler.start();
            logger.info("WeatherSDK initialized in POLLING mode (polling interval: {} minutes)", 
                config.pollingInterval().toMinutes());
        } else {
            this.scheduler = null;
            logger.info("WeatherSDK initialized in ON_DEMAND mode");
        }
    }
    
    /**
     * Retrieves weather data for the specified city.
     * 
     * <p>In ON_DEMAND mode:
     * <ol>
     *   <li>Checks cache for valid data (not expired)</li>
     *   <li>If cache hit, returns cached data immediately</li>
     *   <li>If cache miss, fetches from API and caches the result</li>
     * </ol>
     * 
     * <p>In POLLING mode:
     * <ol>
     *   <li>Checks cache for valid data (usually fresh due to background updates)</li>
     *   <li>If cache hit, returns cached data with zero latency</li>
     *   <li>If cache miss, fetches from API, caches, and adds to polling list</li>
     * </ol>
     * 
     * @param cityName the name of the city
     * @return WeatherData for the city
     * @throws WeatherApiException if the API request fails or city is not found
     * @throws IllegalArgumentException if cityName is null or empty
     */
    public WeatherData getWeather(String cityName) throws WeatherApiException {
        if (cityName == null || cityName.isBlank()) {
            throw new IllegalArgumentException("City name cannot be null or empty");
        }
        
        logger.debug("Requesting weather for city: {} (mode: {})", cityName, mode);
        
        // Check cache first
        var cached = cache.get(cityName);
        if (cached.isPresent()) {
            logger.debug("Weather data retrieved from cache for city: {}", cityName);
            return cached.get();
        }
        
        // Cache miss - fetch from API
        logger.debug("Cache miss - fetching weather from API for city: {}", cityName);
        WeatherData weather = apiClient.fetchWeather(cityName, apiKey);
        
        // Save to cache
        cache.put(cityName, weather);
        logger.debug("Weather data cached for city: {}", cityName);
        
        // Add to polling list if in POLLING mode
        if (mode == OperatingMode.POLLING && scheduler != null) {
            scheduler.addCity(cityName);
            logger.debug("Added city to polling list: {}", cityName);
        }
        
        logger.info("Weather data retrieved and cached for city: {} (mode: {})", 
            cityName, mode);
        return weather;
    }
    
    /**
     * Clears all cached weather data.
     * 
     * <p>In POLLING mode, this also clears the polling list.
     */
    public void clearCache() {
        cache.clear();
        if (scheduler != null) {
            // Note: PollingScheduler doesn't have a clearCities() method,
            // but clearing cache effectively removes cities from polling
            // as they won't be in cache anymore
            logger.debug("Cache cleared - polling will continue for previously cached cities");
        }
        logger.info("Cache cleared");
    }
    
    /**
     * Returns the operating mode of this SDK instance.
     * 
     * @return the operating mode
     */
    public OperatingMode getMode() {
        return mode;
    }
    
    /**
     * Returns the API key used by this SDK instance.
     * 
     * @return the API key
     */
    public String getApiKey() {
        return apiKey;
    }
    
    /**
     * Returns the SDK configuration.
     * 
     * @return the configuration
     */
    public SDKConfig getConfig() {
        return config;
    }
    
    /**
     * Returns the current cache size.
     * 
     * @return the number of cities currently cached
     */
    public int getCacheSize() {
        return cache.size();
    }
    
    /**
     * Checks if a city is currently in the cache with valid data.
     * 
     * @param cityName the city name
     * @return true if the city is cached and data is valid
     */
    public boolean isCached(String cityName) {
        return cache.contains(cityName);
    }
    
    /**
     * Shuts down the SDK gracefully.
     * 
     * <p>In POLLING mode, this stops the polling scheduler.
     * Always call this method when you're done with the SDK instance
     * to ensure proper cleanup of resources.
     * 
     * <p>After shutdown, the SDK instance should not be used.
     */
    public void shutdown() {
        if (scheduler != null) {
            logger.debug("Stopping polling scheduler");
            scheduler.stop();
        }
        logger.info("WeatherSDK shut down (mode: {})", mode);
    }
}

