package com.weather.sdk.scheduler;

import com.weather.sdk.cache.WeatherCache;
import com.weather.sdk.client.WeatherApiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Scheduler for automatically updating weather data in polling mode.
 * 
 * <p>This scheduler periodically fetches weather data for all cities in the cache
 * to ensure zero-latency responses for client requests. It uses Virtual Threads
 * (Java 21) for efficient concurrent execution of update tasks.
 * 
 * <p>The scheduler runs at a fixed interval (default: 5 minutes) and updates
 * all cities that have been added to the polling list.
 * 
 * <p>Features:
 * <ul>
 *   <li>Automatic periodic updates</li>
 *   <li>Virtual Threads for efficient concurrency</li>
 *   <li>Graceful shutdown</li>
 *   <li>Thread-safe city management</li>
 * </ul>
 */
public class PollingScheduler {
    private static final Logger logger = LoggerFactory.getLogger(PollingScheduler.class);
    
    /**
     * Default polling interval in minutes.
     * Weather data is updated every 5 minutes to keep it fresh.
     */
    public static final long DEFAULT_POLLING_INTERVAL_MINUTES = 5;
    
    private final ScheduledExecutorService scheduler;
    private final Set<String> cities;
    private final WeatherCache cache;
    private final WeatherApiClient client;
    private final String apiKey;
    private final AtomicBoolean isRunning;
    private ScheduledFuture<?> scheduledTask;
    
    /**
     * Creates a new PollingScheduler.
     * 
     * @param cache the cache to update
     * @param client the weather API client
     * @param apiKey the API key for authentication
     */
    public PollingScheduler(
            WeatherCache cache, 
            WeatherApiClient client, 
            String apiKey) {
        if (cache == null) {
            throw new IllegalArgumentException("Cache cannot be null");
        }
        if (client == null) {
            throw new IllegalArgumentException("Client cannot be null");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        
        this.cache = cache;
        this.client = client;
        this.apiKey = apiKey;
        this.cities = ConcurrentHashMap.newKeySet();
        this.isRunning = new AtomicBoolean(false);
        
        // Create ScheduledExecutorService with Virtual Threads (Java 21)
        ThreadFactory virtualThreadFactory = Thread.ofVirtual().factory();
        this.scheduler = Executors.newScheduledThreadPool(0, virtualThreadFactory);
        
        logger.debug("PollingScheduler initialized with Virtual Threads");
    }
    
    /**
     * Starts the polling scheduler.
     * 
     * <p>The scheduler will begin updating weather data immediately (initial delay: 0)
     * and then continue at the specified interval.
     * 
     * <p>If the scheduler is already running, this method does nothing.
     */
    public void start() {
        if (isRunning.compareAndSet(false, true)) {
            scheduledTask = scheduler.scheduleAtFixedRate(
                this::updateAllCities,
                0, // Start immediately
                DEFAULT_POLLING_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            );
            
            logger.info("Polling scheduler started with interval: {} minutes", 
                DEFAULT_POLLING_INTERVAL_MINUTES);
        } else {
            logger.warn("Polling scheduler is already running");
        }
    }
    
    /**
     * Starts the polling scheduler with a custom interval.
     * 
     * @param intervalMinutes the polling interval in minutes
     */
    public void start(long intervalMinutes) {
        if (intervalMinutes <= 0) {
            throw new IllegalArgumentException("Interval must be positive");
        }
        
        if (isRunning.compareAndSet(false, true)) {
            scheduledTask = scheduler.scheduleAtFixedRate(
                this::updateAllCities,
                0,
                intervalMinutes,
                TimeUnit.MINUTES
            );
            
            logger.info("Polling scheduler started with custom interval: {} minutes", 
                intervalMinutes);
        } else {
            logger.warn("Polling scheduler is already running");
        }
    }
    
    /**
     * Stops the polling scheduler gracefully.
     * 
     * <p>This method:
     * <ol>
     *   <li>Cancels the scheduled task</li>
     *   <li>Shuts down the executor service</li>
     *   <li>Waits up to 5 seconds for running tasks to complete</li>
     *   <li>Forces shutdown if tasks don't complete in time</li>
     * </ol>
     */
    public void stop() {
        if (!isRunning.compareAndSet(true, false)) {
            logger.warn("Polling scheduler is not running");
            return;
        }
        
        if (scheduledTask != null) {
            scheduledTask.cancel(false);
            logger.debug("Cancelled scheduled polling task");
        }
        
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                logger.warn("Scheduler did not terminate gracefully, forcing shutdown");
                scheduler.shutdownNow();
                
                // Wait a bit more for forced shutdown
                if (!scheduler.awaitTermination(2, TimeUnit.SECONDS)) {
                    logger.error("Scheduler did not terminate after forced shutdown");
                }
            }
        } catch (InterruptedException e) {
            logger.warn("Interrupted while waiting for scheduler shutdown", e);
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        logger.info("Polling scheduler stopped");
    }
    
    /**
     * Adds a city to the polling list.
     * 
     * <p>The city will be automatically updated at each polling interval.
     * 
     * @param cityName the city name to add
     */
    public void addCity(String cityName) {
        if (cityName == null || cityName.isBlank()) {
            throw new IllegalArgumentException("City name cannot be null or empty");
        }
        
        cities.add(cityName);
        logger.debug("Added city to polling: {} (total cities: {})", cityName, cities.size());
    }
    
    /**
     * Removes a city from the polling list.
     * 
     * <p>The city will no longer be automatically updated.
     * 
     * @param cityName the city name to remove
     */
    public void removeCity(String cityName) {
        if (cityName == null || cityName.isBlank()) {
            return;
        }
        
        boolean removed = cities.remove(cityName);
        if (removed) {
            logger.debug("Removed city from polling: {} (remaining cities: {})", 
                cityName, cities.size());
        }
    }
    
    /**
     * Returns the number of cities in the polling list.
     * 
     * @return the number of cities being polled
     */
    public int getCityCount() {
        return cities.size();
    }
    
    /**
     * Checks if the scheduler is currently running.
     * 
     * @return true if the scheduler is running
     */
    public boolean isRunning() {
        return isRunning.get();
    }
    
    /**
     * Updates weather data for all cities in the polling list.
     * 
     * <p>This method is called periodically by the scheduler. Each city update
     * is executed as a separate task using Virtual Threads, allowing concurrent
     * execution without blocking.
     */
    private void updateAllCities() {
        if (cities.isEmpty()) {
            logger.debug("No cities to update in polling");
            return;
        }
        
        logger.debug("Starting update for {} cities", cities.size());
        
        // Execute update tasks for all cities concurrently using Virtual Threads
        cities.forEach(cityName -> {
            PollingTask task = new PollingTask(cityName, apiKey, client, cache);
            scheduler.execute(task);
        });
        
        logger.debug("Submitted update tasks for {} cities", cities.size());
    }
}

