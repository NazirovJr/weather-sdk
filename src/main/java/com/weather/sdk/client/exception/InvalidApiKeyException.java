package com.weather.sdk.client.exception;

/**
 * Exception thrown when the API key is invalid or unauthorized.
 * 
 * <p>This exception corresponds to HTTP status code 401 (Unauthorized).
 * It indicates that the provided API key is either missing, invalid, or expired.
 */
public final class InvalidApiKeyException extends WeatherApiException {
    
    private static final int STATUS_CODE = 401;
    
    /**
     * Creates a new InvalidApiKeyException with the specified message.
     * 
     * @param message the error message
     */
    public InvalidApiKeyException(String message) {
        super(message, STATUS_CODE);
    }
    
    /**
     * Creates a new InvalidApiKeyException with a default message.
     */
    public InvalidApiKeyException() {
        this("Invalid or unauthorized API key. Please check your API key and try again.");
    }
}

