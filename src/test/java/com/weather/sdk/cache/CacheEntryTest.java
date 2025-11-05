package com.weather.sdk.cache;

import com.weather.sdk.model.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import java.time.Instant;

class CacheEntryTest {
    
    @Test
    void testCacheEntryCreation() {
        WeatherInfo weather = new WeatherInfo("Clear", "clear sky");
        Temperature temperature = new Temperature(273.15, 273.15);
        Wind wind = new Wind(0.0);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData data = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            System.currentTimeMillis() / 1000,
            sys,
            3600,
            "TestCity"
        );
        
        CacheEntry entry = CacheEntry.of(data);
        
        assertThat(entry.data()).isEqualTo(data);
        assertThat(entry.cachedAt()).isNotNull();
    }
    
    @Test
    void testIsExpired() {
        WeatherData data = createWeatherData();
        
        // Create entry with past timestamp (expired)
        Instant pastTime = Instant.now().minusSeconds(11 * 60);
        CacheEntry expiredEntry = new CacheEntry(data, pastTime);
        
        assertThat(expiredEntry.isExpired(10)).isTrue();
        
        // Create entry with recent timestamp (valid)
        CacheEntry validEntry = CacheEntry.of(data);
        assertThat(validEntry.isExpired(10)).isFalse();
    }
    
    @Test
    void testIsValid() {
        WeatherData data = createWeatherData();
        CacheEntry entry = CacheEntry.of(data);
        
        assertThat(entry.isValid(10)).isTrue();
        
        // Expired entry
        Instant pastTime = Instant.now().minusSeconds(11 * 60);
        CacheEntry expiredEntry = new CacheEntry(data, pastTime);
        assertThat(expiredEntry.isValid(10)).isFalse();
    }
    
    @Test
    void testGetAgeMinutes() throws InterruptedException {
        WeatherData data = createWeatherData();
        CacheEntry entry = CacheEntry.of(data);
        
        Thread.sleep(100); // Wait a bit
        
        long age = entry.getAgeMinutes();
        assertThat(age).isGreaterThanOrEqualTo(0);
    }
    
    @Test
    void testOf() {
        WeatherData data = createWeatherData();
        CacheEntry entry = CacheEntry.of(data);
        
        assertThat(entry.data()).isEqualTo(data);
        assertThat(entry.cachedAt()).isNotNull();
    }
    
    @Test
    void testOfWithTimestamp() {
        WeatherData data = createWeatherData();
        Instant timestamp = Instant.now().minusSeconds(5 * 60);
        CacheEntry entry = CacheEntry.of(data, timestamp);
        
        assertThat(entry.data()).isEqualTo(data);
        assertThat(entry.cachedAt()).isEqualTo(timestamp);
    }
    
    private WeatherData createWeatherData() {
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
            "TestCity"
        );
    }
}

