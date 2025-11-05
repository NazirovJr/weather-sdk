package com.weather.sdk.client.exception;

/**
 * Exception thrown when the requested city is not found.
 * 
 * <p>This exception corresponds to HTTP status code 404 (Not Found).
 * It indicates that the city name provided does not match any location
 * in the OpenWeatherMap database.
 * 
 * @param cityName the city name that was not found
 */
public final class CityNotFoundException extends WeatherApiException {
    
    private static final int STATUS_CODE = 404;
    
    /**
     * Creates a new CityNotFoundException for the specified city.
     * 
     * @param cityName the city name that was not found
     */
    public CityNotFoundException(String cityName) {
        super("City not found: " + cityName, STATUS_CODE);
    }
    
    /**
     * Creates a new CityNotFoundException with a custom message.
     * 
     * @param cityName the city name that was not found
     * @param message additional error message
     */
    public CityNotFoundException(String cityName, String message) {
        super("City not found: " + cityName + ". " + message, STATUS_CODE);
    }
}

