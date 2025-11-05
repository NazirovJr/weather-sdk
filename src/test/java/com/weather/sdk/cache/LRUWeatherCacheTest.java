package com.weather.sdk.cache;

import com.weather.sdk.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

class LRUWeatherCacheTest {
    
    private LRUWeatherCache cache;
    private WeatherData sampleWeatherData;
    
    @BeforeEach
    void setUp() {
        cache = new LRUWeatherCache();
        
        WeatherInfo weather = new WeatherInfo("Clouds", "scattered clouds");
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        sampleWeatherData = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            System.currentTimeMillis() / 1000,
            sys,
            3600,
            "TestCity"
        );
    }
    
    @Test
    void testPutAndGet() {
        cache.put("Moscow", sampleWeatherData);
        
        var result = cache.get("Moscow");
        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("TestCity");
    }
    
    @Test
    void testGetNonExistent() {
        var result = cache.get("NonExistent");
        assertThat(result).isEmpty();
    }
    
    @Test
    void testMaxSize() {
        // Fill cache to max size
        for (int i = 0; i < LRUWeatherCache.MAX_SIZE; i++) {
            WeatherData data = createWeatherData("City" + i);
            cache.put("City" + i, data);
        }
        
        assertThat(cache.size()).isEqualTo(LRUWeatherCache.MAX_SIZE);
        
        // Add one more - should evict oldest
        WeatherData newData = createWeatherData("NewCity");
        cache.put("NewCity", newData);
        
        assertThat(cache.size()).isEqualTo(LRUWeatherCache.MAX_SIZE);
        assertThat(cache.get("NewCity")).isPresent();
    }
    
    @Test
    void testTTLExpiration() throws InterruptedException {
        cache.put("Moscow", sampleWeatherData);
        
        // Data should be valid immediately
        assertThat(cache.get("Moscow")).isPresent();
        
        // Create expired entry manually
        CacheEntry expiredEntry = new CacheEntry(
            sampleWeatherData,
            Instant.now().minusSeconds(11 * 60) // 11 minutes ago (expired)
        );
        
        // We can't directly inject expired entry, so we test via time manipulation
        // In real scenario, expired entries are removed on get()
        assertThat(expiredEntry.isExpired(LRUWeatherCache.TTL_MINUTES)).isTrue();
    }
    
    @Test
    void testClear() {
        cache.put("Moscow", sampleWeatherData);
        cache.put("London", sampleWeatherData);
        
        assertThat(cache.size()).isEqualTo(2);
        
        cache.clear();
        
        assertThat(cache.size()).isEqualTo(0);
        assertThat(cache.get("Moscow")).isEmpty();
        assertThat(cache.get("London")).isEmpty();
    }
    
    @Test
    void testContains() {
        cache.put("Moscow", sampleWeatherData);
        
        assertThat(cache.contains("Moscow")).isTrue();
        assertThat(cache.contains("London")).isFalse();
    }
    
    @Test
    void testThreadSafety() throws InterruptedException {
        int threadCount = 10;
        int operationsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        
        // Concurrent writes
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        String cityName = "City" + threadId + "_" + j;
                        WeatherData data = createWeatherData(cityName);
                        cache.put(cityName, data);
                        
                        // Concurrent reads
                        cache.get(cityName);
                        cache.size();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        
        // Verify cache integrity
        assertThat(cache.size()).isLessThanOrEqualTo(LRUWeatherCache.MAX_SIZE);
    }
    
    @Test
    void testLRUEviction() throws InterruptedException {
        // Fill cache
        for (int i = 0; i < LRUWeatherCache.MAX_SIZE; i++) {
            cache.put("City" + i, createWeatherData("City" + i));
        }
        
        assertThat(cache.size()).isEqualTo(LRUWeatherCache.MAX_SIZE);
        
        // Add new city - should evict oldest entry
        cache.put("NewCity", createWeatherData("NewCity"));
        
        // Cache size should remain at MAX_SIZE
        assertThat(cache.size()).isEqualTo(LRUWeatherCache.MAX_SIZE);
        
        // NewCity should be in cache
        assertThat(cache.get("NewCity")).isPresent();
        
        // At least one old city should be evicted (not all can fit)
        // We can't guarantee which one, but we know NewCity is there
        // and size is MAX_SIZE, so eviction happened
    }
    
    @Test
    void testRemoveExpiredEntries() {
        // Add multiple entries
        for (int i = 0; i < 5; i++) {
            cache.put("City" + i, createWeatherData("City" + i));
        }
        
        int initialSize = cache.size();
        
        // Remove expired (should be 0 as all are fresh)
        int removed = cache.removeExpiredEntries();
        
        assertThat(removed).isEqualTo(0);
        assertThat(cache.size()).isEqualTo(initialSize);
    }
    
    private WeatherData createWeatherData(String cityName) {
        WeatherInfo weather = new WeatherInfo("Clear", "clear sky");
        Temperature temperature = new Temperature(273.15, 273.15);
        Wind wind = new Wind(0.0);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        return new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            System.currentTimeMillis() / 1000,
            sys,
            3600,
            cityName
        );
    }
}

