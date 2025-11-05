package com.weather.sdk.client.exception;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class WeatherApiExceptionTest {
    
    @Test
    void testInvalidApiKeyException() {
        InvalidApiKeyException e = new InvalidApiKeyException("Invalid key");
        
        assertThat(e.getStatusCode()).isEqualTo(401);
        assertThat(e.isClientError()).isTrue();
        assertThat(e.isServerError()).isFalse();
        assertThat(e.isNetworkError()).isFalse();
    }
    
    @Test
    void testCityNotFoundException() {
        CityNotFoundException e = new CityNotFoundException("Moscow");
        
        assertThat(e.getStatusCode()).isEqualTo(404);
        assertThat(e.getMessage()).contains("Moscow");
        assertThat(e.isClientError()).isTrue();
    }
    
    @Test
    void testApiRateLimitException() {
        ApiRateLimitException e = new ApiRateLimitException();
        
        assertThat(e.getStatusCode()).isEqualTo(429);
        assertThat(e.isClientError()).isTrue();
    }
    
    @Test
    void testApiRateLimitExceptionWithRetryAfter() {
        ApiRateLimitException e = new ApiRateLimitException(60);
        
        assertThat(e.getStatusCode()).isEqualTo(429);
        assertThat(e.getMessage()).contains("60");
    }
    
    @Test
    void testNetworkException() {
        NetworkException e = new NetworkException("Connection failed", new RuntimeException());
        
        assertThat(e.getStatusCode()).isEqualTo(0);
        assertThat(e.isNetworkError()).isTrue();
        assertThat(e.isClientError()).isFalse();
        assertThat(e.isServerError()).isFalse();
    }
}

