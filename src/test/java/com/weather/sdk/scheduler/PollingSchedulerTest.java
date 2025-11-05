package com.weather.sdk.scheduler;

import com.weather.sdk.cache.LRUWeatherCache;
import com.weather.sdk.cache.WeatherCache;
import com.weather.sdk.client.WeatherApiClient;
import com.weather.sdk.client.exception.WeatherApiException;
import com.weather.sdk.client.exception.CityNotFoundException;
import com.weather.sdk.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.concurrent.TimeUnit;

class PollingSchedulerTest {
    
    @Mock
    private WeatherApiClient mockClient;
    
    private WeatherCache cache;
    private PollingScheduler scheduler;
    private String apiKey = "test-api-key";
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        cache = new LRUWeatherCache();
        scheduler = new PollingScheduler(cache, mockClient, apiKey);
    }
    
    @Test
    void testAddCity() {
        scheduler.addCity("Moscow");
        scheduler.addCity("London");
        
        assertThat(scheduler.getCityCount()).isEqualTo(2);
    }
    
    @Test
    void testRemoveCity() {
        scheduler.addCity("Moscow");
        scheduler.addCity("London");
        
        scheduler.removeCity("Moscow");
        
        assertThat(scheduler.getCityCount()).isEqualTo(1);
    }
    
    @Test
    void testStartAndStop() {
        assertThat(scheduler.isRunning()).isFalse();
        
        scheduler.start();
        
        assertThat(scheduler.isRunning()).isTrue();
        
        scheduler.stop();
        
        assertThat(scheduler.isRunning()).isFalse();
    }
    
    @Test
    void testStartMultipleTimes() {
        scheduler.start();
        assertThat(scheduler.isRunning()).isTrue();
        
        // Starting again should not create multiple tasks
        scheduler.start();
        assertThat(scheduler.isRunning()).isTrue();
        
        scheduler.stop();
    }
    
    @Test
    void testPollingTask() throws WeatherApiException {
        WeatherInfo weather = new WeatherInfo("Clear", "clear sky");
        Temperature temperature = new Temperature(273.15, 273.15);
        Wind wind = new Wind(0.0);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData weatherData = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            System.currentTimeMillis() / 1000,
            sys,
            3600,
            "Moscow"
        );
        
        when(mockClient.fetchWeather(eq("Moscow"), eq(apiKey))).thenReturn(weatherData);
        
        PollingTask task = new PollingTask("Moscow", apiKey, mockClient, cache);
        task.run();
        
        assertThat(cache.get("Moscow")).isPresent();
        verify(mockClient, times(1)).fetchWeather("Moscow", apiKey);
    }
    
    @Test
    void testPollingTaskWithError() throws WeatherApiException {
        when(mockClient.fetchWeather(eq("InvalidCity"), eq(apiKey)))
            .thenThrow(new CityNotFoundException("InvalidCity"));
        
        PollingTask task = new PollingTask("InvalidCity", apiKey, mockClient, cache);
        
        // Should not throw exception, just log error
        assertThatCode(() -> task.run()).doesNotThrowAnyException();
        
        assertThat(cache.get("InvalidCity")).isEmpty();
    }
    
    @Test
    void testAddCityWithNull() {
        assertThatThrownBy(() -> scheduler.addCity(null))
            .isInstanceOf(IllegalArgumentException.class);
        
        assertThatThrownBy(() -> scheduler.addCity(""))
            .isInstanceOf(IllegalArgumentException.class);
    }
    
    @Test
    void testStopWhenNotRunning() {
        // Should not throw exception
        assertThatCode(() -> scheduler.stop()).doesNotThrowAnyException();
    }
}

