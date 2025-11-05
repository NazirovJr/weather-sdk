package com.weather.sdk.client.exception;

/**
 * Exception thrown when a network error occurs while communicating with the API.
 * 
 * <p>This exception is used for network-related errors such as:
 * <ul>
 *   <li>Connection timeouts</li>
 *   <li>Connection failures</li>
 *   <li>DNS resolution failures</li>
 *   <li>SSL/TLS errors</li>
 *   <li>Other network I/O errors</li>
 * </ul>
 * 
 * <p>This exception has status code 0 to indicate it's not an HTTP error.
 */
public final class NetworkException extends WeatherApiException {
    
    private static final int STATUS_CODE = 0;
    
    /**
     * Creates a new NetworkException with the specified message and cause.
     * 
     * @param message the error message
     * @param cause the underlying cause of the network error
     */
    public NetworkException(String message, Throwable cause) {
        super(message, cause, STATUS_CODE);
    }
    
    /**
     * Creates a new NetworkException with the specified message.
     * 
     * @param message the error message
     */
    public NetworkException(String message) {
        super(message, STATUS_CODE);
    }
    
    /**
     * Creates a new NetworkException with a default message.
     */
    public NetworkException() {
        this("Network error occurred while communicating with the API.");
    }
}

