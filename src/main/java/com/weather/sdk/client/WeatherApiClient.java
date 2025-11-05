package com.weather.sdk.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

import com.weather.sdk.client.exception.*;
import com.weather.sdk.model.WeatherData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP client for accessing OpenWeatherMap API.
 * 
 * <p>This client uses Java's built-in HttpClient with Virtual Threads (Java 21)
 * for efficient asynchronous operations. It handles all HTTP communication
 * with the OpenWeatherMap API and provides both synchronous and asynchronous methods.
 */
public class WeatherApiClient {
    private static final Logger logger = LoggerFactory.getLogger(WeatherApiClient.class);
    
    private static final String BASE_URL = "https://api.openweathermap.org/data/2.5/weather";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    
    private final HttpClient httpClient;
    private final ApiResponseMapper mapper;
    
    /**
     * Creates a new WeatherApiClient with Virtual Threads executor.
     * 
     * <p>Virtual Threads provide lightweight concurrency, allowing thousands
     * of concurrent requests without the overhead of platform threads.
     */
    public WeatherApiClient() {
        // Use Virtual Threads executor (Java 21)
        this.httpClient = HttpClient.newBuilder()
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
        this.mapper = new ApiResponseMapper();
        logger.debug("WeatherApiClient initialized with Virtual Threads");
    }
    
    /**
     * Fetches weather data for a given city synchronously.
     * 
     * @param cityName the name of the city
     * @param apiKey the OpenWeatherMap API key
     * @return WeatherData for the city
     * @throws WeatherApiException if the request fails or the API returns an error
     */
    public WeatherData fetchWeather(String cityName, String apiKey) 
            throws WeatherApiException {
        if (cityName == null || cityName.isBlank()) {
            throw new IllegalArgumentException("City name cannot be null or empty");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("API key cannot be null or empty");
        }
        
        try {
            // URL encode the city name to handle special characters
            String encodedCityName = URLEncoder.encode(cityName, StandardCharsets.UTF_8);
            URI uri = URI.create(
                BASE_URL + "?q=" + encodedCityName + "&appid=" + apiKey + "&units=metric"
            );
            
            logger.debug("Fetching weather for city: {}", cityName);
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .header("Accept", "application/json")
                .build();
            
            HttpResponse<String> response = httpClient.send(
                request, 
                HttpResponse.BodyHandlers.ofString()
            );
            
            logger.debug("Received response with status code: {}", response.statusCode());
            return handleResponse(response);
            
        } catch (java.net.http.HttpTimeoutException e) {
            logger.error("Request timeout for city: {}", cityName, e);
            throw new NetworkException("Request timeout", e);
        } catch (java.io.IOException e) {
            logger.error("Network error for city: {}", cityName, e);
            throw new NetworkException("Network error: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("Request interrupted for city: {}", cityName, e);
            throw new NetworkException("Request interrupted", e);
        }
    }
    
    /**
     * Fetches weather data for a given city asynchronously.
     * 
     * <p>This method uses Virtual Threads for non-blocking execution.
     * The returned CompletableFuture will complete with the WeatherData
     * or throw a RuntimeException wrapping the WeatherApiException.
     * 
     * @param cityName the name of the city
     * @param apiKey the OpenWeatherMap API key
     * @return CompletableFuture that completes with WeatherData
     */
    public CompletableFuture<WeatherData> fetchWeatherAsync(String cityName, String apiKey) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return fetchWeather(cityName, apiKey);
            } catch (WeatherApiException e) {
                logger.error("Async request failed for city: {}", cityName, e);
                throw new RuntimeException(e);
            }
        }, Executors.newVirtualThreadPerTaskExecutor());
    }
    
    /**
     * Handles the HTTP response and maps status codes to appropriate exceptions.
     * 
     * @param response the HTTP response
     * @return WeatherData if successful
     * @throws WeatherApiException if the response indicates an error
     */
    private WeatherData handleResponse(HttpResponse<String> response) 
            throws WeatherApiException {
        int statusCode = response.statusCode();
        String body = response.body();
        
        logger.debug("Handling response with status code: {}", statusCode);
        
        switch (statusCode) {
            case 200 -> {
                return mapper.mapResponse(body);
            }
            case 401 -> {
                logger.warn("Invalid API key - status 401");
                throw new InvalidApiKeyException("Invalid API key");
            }
            case 404 -> {
                logger.warn("City not found - status 404");
                // Try to extract city name from error message if possible
                String cityName = extractCityNameFromError(body);
                throw new CityNotFoundException(cityName != null ? cityName : "Unknown");
            }
            case 429 -> {
                logger.warn("Rate limit exceeded - status 429");
                // Try to extract retry-after header
                String retryAfter = response.headers().firstValue("Retry-After").orElse(null);
                if (retryAfter != null) {
                    try {
                        long retrySeconds = Long.parseLong(retryAfter);
                        throw new ApiRateLimitException(retrySeconds);
                    } catch (NumberFormatException e) {
                        throw new ApiRateLimitException();
                    }
                }
                throw new ApiRateLimitException();
            }
            case 500, 502, 503, 504 -> {
                logger.error("Server error - status {}", statusCode);
                throw new WeatherApiException(
                    "Server error: " + statusCode,
                    statusCode
                );
            }
            default -> {
                logger.error("Unexpected status code: {}", statusCode);
                throw new WeatherApiException(
                    "Unexpected API response: " + statusCode,
                    statusCode
                );
            }
        }
    }
    
    /**
     * Attempts to extract city name from error response body.
     * 
     * @param body the response body
     * @return city name if found, null otherwise
     */
    private String extractCityNameFromError(String body) {
        try {
            // Try to parse JSON error response
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            var node = mapper.readTree(body);
            if (node.has("message")) {
                String message = node.get("message").asText();
                // Try to extract city name from message
                // OpenWeatherMap typically returns "city not found" messages
                return message;
            }
        } catch (Exception e) {
            logger.debug("Could not parse error response body", e);
        }
        return null;
    }
}

