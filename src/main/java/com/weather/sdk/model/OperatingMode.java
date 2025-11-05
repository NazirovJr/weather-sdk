package com.weather.sdk.model;

/**
 * Operating mode for the Weather SDK.
 * 
 * <p>ON_DEMAND - SDK updates weather information only on customer requests.
 * <p>POLLING - SDK periodically requests new weather information for all stored locations
 * to have zero-latency response for customer requests.
 */
public enum OperatingMode {
    /**
     * On-demand mode: weather data is fetched only when requested by the client.
     */
    ON_DEMAND,
    
    /**
     * Polling mode: weather data is automatically updated in the background
     * for all cached cities to provide zero-latency responses.
     */
    POLLING
}

