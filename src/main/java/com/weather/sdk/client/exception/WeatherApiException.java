package com.weather.sdk.client.exception;

/**
 * Base sealed exception class for all Weather API related errors.
 * 
 * <p>This sealed class ensures type-safe exception handling by allowing only
 * specific exception types to extend it:
 * <ul>
 *   <li>{@link InvalidApiKeyException} - Invalid API key (401)</li>
 *   <li>{@link CityNotFoundException} - City not found (404)</li>
 *   <li>{@link ApiRateLimitException} - Rate limit exceeded (429)</li>
 *   <li>{@link NetworkException} - Network errors (0 or connection issues)</li>
 * </ul>
 * 
 * @param message Error message
 * @param statusCode HTTP status code (0 for network errors)
 */
public sealed class WeatherApiException extends Exception
    permits InvalidApiKeyException, CityNotFoundException, 
            ApiRateLimitException, NetworkException {
    
    private final int statusCode;
    
    /**
     * Creates a new WeatherApiException with the specified message and status code.
     * 
     * @param message the error message
     * @param statusCode the HTTP status code
     */
    public WeatherApiException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }
    
    /**
     * Creates a new WeatherApiException with the specified message, cause, and status code.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     * @param statusCode the HTTP status code
     */
    public WeatherApiException(String message, Throwable cause, int statusCode) {
        super(message, cause);
        this.statusCode = statusCode;
    }
    
    /**
     * Returns the HTTP status code associated with this exception.
     * 
     * @return the status code (0 for network errors)
     */
    public int getStatusCode() {
        return statusCode;
    }
    
    /**
     * Checks if this is a client error (4xx).
     * 
     * @return true if status code is in 400-499 range
     */
    public boolean isClientError() {
        return statusCode >= 400 && statusCode < 500;
    }
    
    /**
     * Checks if this is a server error (5xx).
     * 
     * @return true if status code is in 500-599 range
     */
    public boolean isServerError() {
        return statusCode >= 500 && statusCode < 600;
    }
    
    /**
     * Checks if this is a network error (status code 0).
     * 
     * @return true if status code is 0
     */
    public boolean isNetworkError() {
        return statusCode == 0;
    }
}

