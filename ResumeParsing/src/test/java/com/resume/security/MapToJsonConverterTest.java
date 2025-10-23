package com.resume.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MapToJsonConverterTest {

    private MapToJsonConverter converter;

    @BeforeEach
    void setUp() {
        converter = new MapToJsonConverter();
    }

    @Test
    void testConvertToDatabaseColumn() {
        Map<String, String> data = new HashMap<>();
        data.put("name", "Chandu");
        data.put("email", "test@example.com");

        String json = converter.convertToDatabaseColumn(data);
        assertThat(json).contains("Chandu").contains("test@example.com");
    }

    @Test
    void testConvertToEntityAttribute() {
        String json = "{\"name\":\"Chandu\",\"email\":\"test@example.com\"}";
        Map<String, String> map = converter.convertToEntityAttribute(json);

        assertThat(map).containsEntry("name", "Chandu");
        assertThat(map).containsEntry("email", "test@example.com");
    }

    @Test
    void testNullAndEmptyInput() {
        assertThat(converter.convertToEntityAttribute(null)).isEmpty();
        assertThat(converter.convertToEntityAttribute("")).isEmpty();
    }

    @Test
    void testInvalidJson() {
        Map<String, String> map = converter.convertToEntityAttribute("invalid-json");
        assertThat(map).isEmpty();
    }
}
