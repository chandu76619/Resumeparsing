package com.resume.Authenticationservice;

import com.resume.Authentication.MicrosoftGraphService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MicrosoftGraphServiceTest {

    @InjectMocks
    private MicrosoftGraphService graphService;

    @Mock
    private RestTemplate restTemplate;

    private String accessToken;
    private Map<String, Object> requestBody;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        accessToken = "dummyAccessToken";

        requestBody = new HashMap<>();
        requestBody.put("changeType", "created");
        requestBody.put("notificationUrl", "https://example.com/api/notifications");
        requestBody.put("resource", "/me/messages");
        requestBody.put("expirationDateTime", "2025-10-14T18:23:45.9356913Z");
        requestBody.put("clientState", "secretClientValue");
    }

    // ✅ Successful subscription creation
    @Test
    void testCreateSubscription_Success() {
        Map<String, Object> mockResponseBody = Map.of("id", "12345", "status", "active");
        ResponseEntity<Map> mockResponse = new ResponseEntity<>(mockResponseBody, HttpStatus.CREATED);

        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)
        )).thenReturn(mockResponse);

        Map<String, Object> result = graphService.createSubscription(accessToken, requestBody);

        assertNotNull(result);
        assertEquals("12345", result.get("id"));
        assertEquals("active", result.get("status"));
    }

    // ⚠️ Subscription creation failure (HTTP 400)
    @Test
    void testCreateSubscription_Failure() {
        ResponseEntity<Map> mockResponse = new ResponseEntity<>(Map.of("error", "Bad Request"), HttpStatus.BAD_REQUEST);

        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)
        )).thenReturn(mockResponse);

        Map<String, Object> result = graphService.createSubscription(accessToken, requestBody);

        assertTrue(result.containsKey("error"));
        assertEquals("Failed to create subscription", result.get("error"));
    }

    // ❌ Exception handling in subscription creation
    @Test
    void testCreateSubscription_Exception() {
        // Mock RestTemplate to throw an exception
        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RuntimeException("Connection error"));

        // Act
        Map<String, Object> result = graphService.createSubscription(accessToken, requestBody);

        // Assert
        assertNotNull(result);
        assertTrue(result.containsKey("error"));
        assertEquals("Connection error", result.get("error"));
    }


    // ✅ Get subscriptions success
    @Test
    void testGetSubscriptions_Success() {
        Map<String, Object> mockResponseBody = Map.of("value", new String[]{"sub1", "sub2"});
        ResponseEntity<Map> mockResponse = new ResponseEntity<>(mockResponseBody, HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)
        )).thenReturn(mockResponse);

        Map<String, Object> result = graphService.getSubscriptions(accessToken);

        assertEquals(mockResponseBody, result);
        verify(restTemplate, times(1)).exchange(
                anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)
        );
    }

    // ⚠️ Get subscriptions failure (HTTP 401)
    @Test
    void testGetSubscriptions_Unauthorized() {
        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)
        )).thenThrow(HttpClientErrorException.create(
                HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null
        ));

        Map<String, Object> result = graphService.getSubscriptions(accessToken);

        assertTrue(result.containsKey("error"));
        assertTrue(result.get("error").toString().contains("401"));
    }


    // ✅ Delete subscription success
    @Test
    void testDeleteSubscription_Success() {
        ResponseEntity<Void> mockResponse = new ResponseEntity<>(HttpStatus.NO_CONTENT);

        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.DELETE), any(HttpEntity.class), eq(Void.class)
        )).thenReturn(mockResponse);

        assertDoesNotThrow(() -> graphService.deleteSubscription(accessToken, "12345"));
    }

    // ❌ Delete subscription exception
    @Test
    void testDeleteSubscription_Exception() {
        when(restTemplate.exchange(
                anyString(), eq(HttpMethod.DELETE), any(HttpEntity.class), eq(Void.class)
        )).thenThrow(new RuntimeException("Delete failed"));

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                graphService.deleteSubscription(accessToken, "12345")
        );

        assertEquals("Delete failed", exception.getMessage());
    }
}
