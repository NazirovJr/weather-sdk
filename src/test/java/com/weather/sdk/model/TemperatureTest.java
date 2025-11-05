package com.weather.sdk.model;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class TemperatureTest {
    
    @Test
    void testTemperatureCreation() {
        Temperature temp = new Temperature(269.6, 267.57);
        
        assertThat(temp.temp()).isEqualTo(269.6);
        assertThat(temp.feelsLike()).isEqualTo(267.57);
    }
    
    @Test
    void testIsValid() {
        Temperature validTemp = new Temperature(269.6, 267.57);
        assertThat(validTemp.isValid()).isTrue();
        
        Temperature tooCold = new Temperature(100.0, 100.0);
        assertThat(tooCold.isValid()).isFalse();
        
        Temperature tooHot = new Temperature(400.0, 400.0);
        assertThat(tooHot.isValid()).isFalse();
    }
}

