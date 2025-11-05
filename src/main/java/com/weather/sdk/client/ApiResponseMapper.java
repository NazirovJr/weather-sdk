package com.weather.sdk.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.weather.sdk.model.*;
import com.weather.sdk.client.exception.WeatherApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mapper for converting OpenWeatherMap API JSON response to WeatherData model.
 * 
 * <p>This class handles the transformation from OpenWeatherMap API response format
 * to the SDK's required WeatherData structure.
 */
public class ApiResponseMapper {
    private static final Logger logger = LoggerFactory.getLogger(ApiResponseMapper.class);
    
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, false);
    
    /**
     * Maps the OpenWeatherMap API JSON response to WeatherData.
     * 
     * <p>The OpenWeatherMap API returns data in a different structure than required.
     * This method transforms:
     * <ul>
     *   <li>/weather[0]/main -> weather.main</li>
     *   <li>/weather[0]/description -> weather.description</li>
     *   <li>/main/temp -> temperature.temp</li>
     *   <li>/main/feels_like -> temperature.feels_like</li>
     *   <li>/wind/speed -> wind.speed</li>
     *   <li>/sys/sunrise -> sys.sunrise</li>
     *   <li>/sys/sunset -> sys.sunset</li>
     *   <li>/dt -> datetime</li>
     * </ul>
     * 
     * @param jsonResponse the JSON response string from the API
     * @return WeatherData object
     * @throws WeatherApiException if parsing fails
     */
    public WeatherData mapResponse(String jsonResponse) throws WeatherApiException {
        try {
            JsonNode root = MAPPER.readTree(jsonResponse);
            
            // Extract weather information (first element from weather array)
            JsonNode weatherArray = root.get("weather");
            if (weatherArray == null || !weatherArray.isArray() || weatherArray.size() == 0) {
                throw new WeatherApiException(
                    "Weather data is missing or invalid in API response",
                    500
                );
            }
            
            JsonNode weatherNode = weatherArray.get(0);
            WeatherInfo weather = new WeatherInfo(
                weatherNode.get("main").asText(""),
                weatherNode.get("description").asText("")
            );
            
            // Extract temperature information
            JsonNode mainNode = root.get("main");
            if (mainNode == null) {
                throw new WeatherApiException(
                    "Temperature data is missing in API response",
                    500
                );
            }
            
            Temperature temperature = new Temperature(
                mainNode.get("temp").asDouble(0.0),
                mainNode.get("feels_like").asDouble(0.0)
            );
            
            // Extract wind information
            JsonNode windNode = root.get("wind");
            Wind wind = new Wind(
                windNode != null ? windNode.get("speed").asDouble(0.0) : 0.0
            );
            
            // Extract system information (sunrise/sunset)
            JsonNode sysNode = root.get("sys");
            if (sysNode == null) {
                throw new WeatherApiException(
                    "System data is missing in API response",
                    500
                );
            }
            
            SystemInfo sys = new SystemInfo(
                sysNode.get("sunrise").asLong(0),
                sysNode.get("sunset").asLong(0)
            );
            
            // Extract other fields
            int visibility = root.has("visibility") ? root.get("visibility").asInt(0) : 0;
            long datetime = root.get("dt").asLong(0);
            int timezone = root.has("timezone") ? root.get("timezone").asInt(0) : 0;
            String name = root.get("name").asText("");
            
            WeatherData weatherData = new WeatherData(
                weather,
                temperature,
                visibility,
                wind,
                datetime,
                sys,
                timezone,
                name
            );
            
            // Validate the mapped data
            if (!weatherData.isValid()) {
                logger.warn("Mapped weather data validation failed: {}", weatherData);
            }
            
            logger.debug("Successfully mapped weather data for city: {}", name);
            return weatherData;
            
        } catch (WeatherApiException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to parse API response", e);
            throw new WeatherApiException(
                "Failed to parse API response: " + e.getMessage(),
                e,
                500
            );
        }
    }
}

