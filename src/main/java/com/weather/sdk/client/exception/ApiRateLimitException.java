package com.weather.sdk.client.exception;

/**
 * Exception thrown when the API rate limit is exceeded.
 * 
 * <p>This exception corresponds to HTTP status code 429 (Too Many Requests).
 * It indicates that the client has exceeded the maximum number of requests
 * allowed by the API in a given time period.
 * 
 * <p>Clients should implement exponential backoff when encountering this exception.
 */
public final class ApiRateLimitException extends WeatherApiException {
    
    private static final int STATUS_CODE = 429;
    
    /**
     * Creates a new ApiRateLimitException with the specified message.
     * 
     * @param message the error message
     */
    public ApiRateLimitException(String message) {
        super(message, STATUS_CODE);
    }
    
    /**
     * Creates a new ApiRateLimitException with a default message.
     */
    public ApiRateLimitException() {
        this("API rate limit exceeded. Please wait before making more requests.");
    }
    
    /**
     * Creates a new ApiRateLimitException with retry-after information.
     * 
     * @param retryAfterSeconds seconds to wait before retrying
     */
    public ApiRateLimitException(long retryAfterSeconds) {
        this("API rate limit exceeded. Please retry after " + retryAfterSeconds + " seconds.");
    }
}

