package com.resume.Authenticationservice;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestTemplate;

import com.resume.Authentication.MicrosoftTokenService;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MicrosoftTokenServiceTest {

    @InjectMocks
    private MicrosoftTokenService microsoftTokenService;

    @Mock
    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Set required fields manually since @Value won't inject in tests
        microsoftTokenService = new MicrosoftTokenService();
        microsoftTokenService.getClass(); // just to avoid warning
        try {
            java.lang.reflect.Field clientIdField = MicrosoftTokenService.class.getDeclaredField("clientId");
            clientIdField.setAccessible(true);
            clientIdField.set(microsoftTokenService, "test-client-id");

            java.lang.reflect.Field clientSecretField = MicrosoftTokenService.class.getDeclaredField("clientSecret");
            clientSecretField.setAccessible(true);
            clientSecretField.set(microsoftTokenService, "test-secret");

            java.lang.reflect.Field tenantIdField = MicrosoftTokenService.class.getDeclaredField("tenantId");
            tenantIdField.setAccessible(true);
            tenantIdField.set(microsoftTokenService, "test-tenant");

            java.lang.reflect.Field redirectUriField = MicrosoftTokenService.class.getDeclaredField("redirectUri");
            redirectUriField.setAccessible(true);
            redirectUriField.set(microsoftTokenService, "https://example.com/redirect");

            java.lang.reflect.Field restTemplateField = MicrosoftTokenService.class.getDeclaredField("restTemplate");
            restTemplateField.setAccessible(true);
            restTemplateField.set(microsoftTokenService, restTemplate);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testGetToken_Success() {
        // Arrange
        String authorizationCode = "sample-code";
        String url = "https://login.microsoftonline.com/test-tenant/oauth2/v2.0/token";

        Map<String, Object> mockResponseBody = new HashMap<>();
        mockResponseBody.put("access_token", "fake-access-token");
        mockResponseBody.put("refresh_token", "fake-refresh-token");

        ResponseEntity<Map> mockResponse = new ResponseEntity<>(mockResponseBody, HttpStatus.OK);
        when(restTemplate.exchange(eq(url), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(mockResponse);

        // Act
        Map<String, Object> response = microsoftTokenService.getToken(authorizationCode);

        // Assert
        assertNotNull(response);
        assertEquals("fake-access-token", response.get("access_token"));
        assertEquals("fake-refresh-token", response.get("refresh_token"));
        verify(restTemplate, times(1))
                .exchange(eq(url), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class));
    }

    @Test
    void testRefreshToken_Success() {
        // Arrange
        String refreshToken = "sample-refresh-token";
        String url = "https://login.microsoftonline.com/test-tenant/oauth2/v2.0/token";

        Map<String, Object> mockResponseBody = new HashMap<>();
        mockResponseBody.put("access_token", "new-access-token");
        mockResponseBody.put("refresh_token", "new-refresh-token");

        ResponseEntity<Map> mockResponse = new ResponseEntity<>(mockResponseBody, HttpStatus.OK);
        when(restTemplate.exchange(eq(url), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)))
                .thenReturn(mockResponse);

        // Act
        Map<String, Object> response = microsoftTokenService.refreshToken(refreshToken);

        // Assert
        assertNotNull(response);
        assertEquals("new-access-token", response.get("access_token"));
        assertEquals("new-refresh-token", response.get("refresh_token"));
        verify(restTemplate, times(1))
                .exchange(eq(url), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class));
    }

    @Test
    void testGetToken_Failure() {
        // Arrange
        String authorizationCode = "bad-code";
        String url = "https://login.microsoftonline.com/test-tenant/oauth2/v2.0/token";

        when(restTemplate.exchange(eq(url), eq(HttpMethod.POST), any(HttpEntity.class), eq(Map.class)))
                .thenThrow(new RuntimeException("Invalid code"));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            microsoftTokenService.getToken(authorizationCode);
        });
        assertTrue(exception.getMessage().contains("Invalid code"));
    }
}
