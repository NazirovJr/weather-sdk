package com.weather.sdk;

import com.weather.sdk.client.exception.WeatherApiException;
import com.weather.sdk.model.OperatingMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class WeatherSDKManagerTest {
    
    private String apiKey1 = "test-api-key-1";
    private String apiKey2 = "test-api-key-2";
    
    @BeforeEach
    void setUp() {
        // Clear all instances before each test
        WeatherSDKManager.clearAll();
    }
    
    @AfterEach
    void tearDown() {
        // Clean up after each test
        WeatherSDKManager.clearAll();
    }
    
    @Test
    void testGetInstance() throws WeatherApiException {
        WeatherSDK sdk1 = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        
        assertThat(sdk1).isNotNull();
        assertThat(sdk1.getApiKey()).isEqualTo(apiKey1);
        assertThat(sdk1.getMode()).isEqualTo(OperatingMode.ON_DEMAND);
    }
    
    @Test
    void testGetInstanceReturnsSameInstance() throws WeatherApiException {
        WeatherSDK sdk1 = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        WeatherSDK sdk2 = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        
        // Should return the same instance
        assertThat(sdk1).isSameAs(sdk2);
    }
    
    @Test
    void testGetInstanceWithDifferentKeys() throws WeatherApiException {
        WeatherSDK sdk1 = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        WeatherSDK sdk2 = WeatherSDKManager.getInstance(apiKey2, OperatingMode.ON_DEMAND);
        
        // Should return different instances
        assertThat(sdk1).isNotSameAs(sdk2);
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(2);
    }
    
    @Test
    void testGetInstanceWithDifferentMode() throws WeatherApiException {
        WeatherSDK sdk1 = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        
        // Should throw exception when trying to create with different mode
        assertThatThrownBy(() -> 
            WeatherSDKManager.getInstance(apiKey1, OperatingMode.POLLING)
        )
            .isInstanceOf(WeatherApiException.class)
            .hasMessageContaining("different mode");
    }
    
    @Test
    void testGetInstanceWithNullApiKey() {
        assertThatThrownBy(() -> 
            WeatherSDKManager.getInstance(null, OperatingMode.ON_DEMAND)
        )
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("API key cannot be null or empty");
    }
    
    @Test
    void testRemoveInstance() throws WeatherApiException {
        WeatherSDK sdk = WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        
        assertThat(WeatherSDKManager.hasInstance(apiKey1)).isTrue();
        
        WeatherSDKManager.removeInstance(apiKey1);
        
        assertThat(WeatherSDKManager.hasInstance(apiKey1)).isFalse();
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(0);
    }
    
    @Test
    void testRemoveNonExistentInstance() {
        // Should not throw exception
        assertThatCode(() -> WeatherSDKManager.removeInstance("non-existent"))
            .doesNotThrowAnyException();
    }
    
    @Test
    void testHasInstance() throws WeatherApiException {
        assertThat(WeatherSDKManager.hasInstance(apiKey1)).isFalse();
        
        WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        
        assertThat(WeatherSDKManager.hasInstance(apiKey1)).isTrue();
    }
    
    @Test
    void testGetInstanceCount() throws WeatherApiException {
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(0);
        
        WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(1);
        
        WeatherSDKManager.getInstance(apiKey2, OperatingMode.POLLING);
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(2);
        
        WeatherSDKManager.removeInstance(apiKey1);
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(1);
    }
    
    @Test
    void testClearAll() throws WeatherApiException {
        WeatherSDKManager.getInstance(apiKey1, OperatingMode.ON_DEMAND);
        WeatherSDKManager.getInstance(apiKey2, OperatingMode.POLLING);
        
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(2);
        
        WeatherSDKManager.clearAll();
        
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(0);
        assertThat(WeatherSDKManager.hasInstance(apiKey1)).isFalse();
        assertThat(WeatherSDKManager.hasInstance(apiKey2)).isFalse();
    }
    
    @Test
    void testConcurrentAccess() throws InterruptedException {
        int threadCount = 10;
        Thread[] threads = new Thread[threadCount];
        
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            threads[i] = new Thread(() -> {
                try {
                    String key = "key-" + threadId;
                    WeatherSDK sdk = WeatherSDKManager.getInstance(key, OperatingMode.ON_DEMAND);
                    assertThat(sdk).isNotNull();
                    
                    // Get same instance again
                    WeatherSDK sdk2 = WeatherSDKManager.getInstance(key, OperatingMode.ON_DEMAND);
                    assertThat(sdk).isSameAs(sdk2);
                } catch (WeatherApiException e) {
                    throw new RuntimeException(e);
                }
            });
        }
        
        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }
        
        // Wait for all threads
        for (Thread thread : threads) {
            thread.join();
        }
        
        assertThat(WeatherSDKManager.getInstanceCount()).isEqualTo(threadCount);
    }
}

