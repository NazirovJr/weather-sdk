package com.weather.sdk.cache;

import com.weather.sdk.model.WeatherData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe LRU (Least Recently Used) cache implementation for weather data.
 * 
 * <p>This cache implementation provides:
 * <ul>
 *   <li>Maximum size limit (10 cities by default)</li>
 *   <li>TTL (Time To Live) support - data expires after 10 minutes</li>
 *   <li>LRU eviction policy - oldest entry is removed when limit is reached</li>
 *   <li>Thread-safe operations using ReentrantReadWriteLock</li>
 * </ul>
 * 
 * <p>The cache automatically removes expired entries when accessed.
 * When the cache reaches its maximum size, the least recently used
 * (oldest by timestamp) entry is evicted.
 */
public class LRUWeatherCache implements WeatherCache {
    private static final Logger logger = LoggerFactory.getLogger(LRUWeatherCache.class);
    
    /**
     * Maximum number of cities that can be cached.
     */
    public static final int MAX_SIZE = 10;
    
    /**
     * Time-to-live in minutes. Weather data is considered fresh for 10 minutes.
     */
    public static final long TTL_MINUTES = 10;
    
    private final Map<String, CacheEntry> cache;
    private final ReentrantReadWriteLock lock;
    
    /**
     * Creates a new LRU weather cache with default settings.
     */
    public LRUWeatherCache() {
        this.cache = new ConcurrentHashMap<>();
        this.lock = new ReentrantReadWriteLock();
        logger.debug("LRUWeatherCache initialized with max size: {} and TTL: {} minutes", 
            MAX_SIZE, TTL_MINUTES);
    }
    
    @Override
    public void put(String cityName, WeatherData data) {
        if (cityName == null || cityName.isBlank()) {
            throw new IllegalArgumentException("City name cannot be null or empty");
        }
        if (data == null) {
            throw new IllegalArgumentException("Weather data cannot be null");
        }
        
        lock.writeLock().lock();
        try {
            // If we've reached the limit and the city is not already in cache
            if (cache.size() >= MAX_SIZE && !cache.containsKey(cityName)) {
                evictLRU();
            }
            
            cache.put(cityName, CacheEntry.of(data));
            logger.debug("Cached weather data for city: {} (cache size: {})", 
                cityName, cache.size());
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public Optional<WeatherData> get(String cityName) {
        if (cityName == null || cityName.isBlank()) {
            return Optional.empty();
        }
        
        lock.readLock().lock();
        try {
            CacheEntry entry = cache.get(cityName);
            if (entry == null) {
                logger.debug("Cache miss for city: {}", cityName);
                return Optional.empty();
            }
            
            // Check if entry has expired
            if (entry.isExpired(TTL_MINUTES)) {
                // Need to upgrade to write lock to remove expired entry
                lock.readLock().unlock();
                lock.writeLock().lock();
                try {
                    // Double-check after acquiring write lock
                    entry = cache.get(cityName);
                    if (entry != null && entry.isExpired(TTL_MINUTES)) {
                        cache.remove(cityName);
                        logger.debug("Removed expired cache entry for city: {} (age: {} minutes)", 
                            cityName, entry.getAgeMinutes());
                        return Optional.empty();
                    }
                    // Entry was updated or removed by another thread, re-check
                    if (entry == null) {
                        return Optional.empty();
                    }
                    // Entry is still valid
                    return Optional.of(entry.data());
                } finally {
                    lock.writeLock().unlock();
                    lock.readLock().lock();
                }
            }
            
            logger.debug("Cache hit for city: {} (age: {} minutes)", 
                cityName, entry.getAgeMinutes());
            return Optional.of(entry.data());
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public void clear() {
        lock.writeLock().lock();
        try {
            int size = cache.size();
            cache.clear();
            logger.info("Cache cleared (removed {} entries)", size);
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public int size() {
        lock.readLock().lock();
        try {
            return cache.size();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public boolean contains(String cityName) {
        return get(cityName).isPresent();
    }
    
    /**
     * Evicts the least recently used (oldest) entry from the cache.
     * 
     * <p>This method is called when the cache reaches its maximum size
     * and a new entry needs to be added. It removes the entry with
     * the oldest cached timestamp.
     * 
     * <p>This method should only be called while holding the write lock.
     */
    private void evictLRU() {
        if (cache.isEmpty()) {
            return;
        }
        
        // Find the entry with the oldest cached timestamp
        String oldestKey = cache.entrySet().stream()
            .min(Map.Entry.comparingByValue(
                (e1, e2) -> e1.cachedAt().compareTo(e2.cachedAt())
            ))
            .map(Map.Entry::getKey)
            .orElse(null);
        
        if (oldestKey != null) {
            CacheEntry removed = cache.remove(oldestKey);
            logger.debug("Evicted LRU entry for city: {} (age: {} minutes)", 
                oldestKey, 
                removed != null ? removed.getAgeMinutes() : 0);
        }
    }
    
    /**
     * Removes expired entries from the cache.
     * 
     * <p>This method can be called periodically to clean up expired entries.
     * It's not required for correct operation, as expired entries are removed
     * on access, but it can help free up memory proactively.
     * 
     * @return the number of expired entries removed
     */
    public int removeExpiredEntries() {
        lock.writeLock().lock();
        try {
            int removedCount = 0;
            var iterator = cache.entrySet().iterator();
            
            while (iterator.hasNext()) {
                var entry = iterator.next();
                if (entry.getValue().isExpired(TTL_MINUTES)) {
                    iterator.remove();
                    removedCount++;
                    logger.debug("Removed expired entry for city: {}", entry.getKey());
                }
            }
            
            if (removedCount > 0) {
                logger.info("Removed {} expired entries from cache", removedCount);
            }
            
            return removedCount;
        } finally {
            lock.writeLock().unlock();
        }
    }
}

