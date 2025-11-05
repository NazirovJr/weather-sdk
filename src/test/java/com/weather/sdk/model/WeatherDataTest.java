package com.weather.sdk.model;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class WeatherDataTest {
    
    @Test
    void testWeatherDataCreation() {
        WeatherInfo weather = new WeatherInfo("Clouds", "scattered clouds");
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData data = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            1675744800L,
            sys,
            3600,
            "Zocca"
        );
        
        assertThat(data.weather()).isEqualTo(weather);
        assertThat(data.temperature()).isEqualTo(temperature);
        assertThat(data.visibility()).isEqualTo(10000);
        assertThat(data.wind()).isEqualTo(wind);
        assertThat(data.datetime()).isEqualTo(1675744800L);
        assertThat(data.sys()).isEqualTo(sys);
        assertThat(data.timezone()).isEqualTo(3600);
        assertThat(data.name()).isEqualTo("Zocca");
    }
    
    @Test
    void testIsValid() {
        WeatherInfo weather = new WeatherInfo("Clouds", "scattered clouds");
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData validData = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            1675744800L,
            sys,
            3600,
            "Zocca"
        );
        
        assertThat(validData.isValid()).isTrue();
    }
    
    @Test
    void testIsValidWithNullWeather() {
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData invalidData = new WeatherData(
            null,
            temperature,
            10000,
            wind,
            1675744800L,
            sys,
            3600,
            "Zocca"
        );
        
        assertThat(invalidData.isValid()).isFalse();
    }
    
    @Test
    void testGetDateTimeAsInstant() {
        WeatherInfo weather = new WeatherInfo("Clouds", "scattered clouds");
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData data = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            1675744800L,
            sys,
            3600,
            "Zocca"
        );
        
        assertThat(data.getDateTimeAsInstant().getEpochSecond()).isEqualTo(1675744800L);
    }
    
    @Test
    void testGetTimezoneOffset() {
        WeatherInfo weather = new WeatherInfo("Clouds", "scattered clouds");
        Temperature temperature = new Temperature(269.6, 267.57);
        Wind wind = new Wind(1.38);
        SystemInfo sys = new SystemInfo(1675751262L, 1675787560L);
        
        WeatherData data = new WeatherData(
            weather,
            temperature,
            10000,
            wind,
            1675744800L,
            sys,
            3600, // UTC+1
            "Zocca"
        );
        
        assertThat(data.getTimezoneOffset()).isEqualTo("+01:00");
    }
}

