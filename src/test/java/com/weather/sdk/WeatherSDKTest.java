package com.weather.sdk;

import com.weather.sdk.client.WeatherApiClient;
import com.weather.sdk.client.exception.*;
import com.weather.sdk.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WeatherSDKTest {
    
    @Mock
    private WeatherApiClient mockClient;
    
    private WeatherSDK sdk;
    private String apiKey = "test-api-key";
    private WeatherData sampleWeatherData;
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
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
            "Moscow"
        );
    }
    
    @Test
    void testCreateWithDefaultConfig() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        
        assertThat(sdk.getApiKey()).isEqualTo(apiKey);
        assertThat(sdk.getMode()).isEqualTo(OperatingMode.ON_DEMAND);
        assertThat(sdk.getCacheSize()).isEqualTo(0);
    }
    
    @Test
    void testCreateWithNullApiKey() {
        assertThatThrownBy(() -> new WeatherSDK(null, OperatingMode.ON_DEMAND))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("API key cannot be null or empty");
    }
    
    @Test
    void testGetWeather() throws WeatherApiException {
        // Note: This test requires dependency injection or reflection to mock the client
        // For now, we test the basic structure
        
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        
        assertThatThrownBy(() -> sdk.getWeather(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("City name cannot be null or empty");
        
        assertThatThrownBy(() -> sdk.getWeather(""))
            .isInstanceOf(IllegalArgumentException.class);
    }
    
    @Test
    void testClearCache() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        
        sdk.clearCache();
        
        assertThat(sdk.getCacheSize()).isEqualTo(0);
    }
    
    @Test
    void testGetMode() {
        WeatherSDK sdkOnDemand = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        assertThat(sdkOnDemand.getMode()).isEqualTo(OperatingMode.ON_DEMAND);
        
        WeatherSDK sdkPolling = new WeatherSDK(apiKey, OperatingMode.POLLING);
        assertThat(sdkPolling.getMode()).isEqualTo(OperatingMode.POLLING);
    }
    
    @Test
    void testGetApiKey() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        assertThat(sdk.getApiKey()).isEqualTo(apiKey);
    }
    
    @Test
    void testGetConfig() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        
        assertThat(sdk.getConfig()).isNotNull();
        assertThat(sdk.getConfig().apiKey()).isEqualTo(apiKey);
        assertThat(sdk.getConfig().mode()).isEqualTo(OperatingMode.ON_DEMAND);
    }
    
    @Test
    void testShutdown() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.POLLING);
        
        // Should not throw exception
        assertThatCode(() -> sdk.shutdown()).doesNotThrowAnyException();
    }
    
    @Test
    void testIsCached() {
        WeatherSDK sdk = new WeatherSDK(apiKey, OperatingMode.ON_DEMAND);
        
        assertThat(sdk.isCached("Moscow")).isFalse();
    }
}

