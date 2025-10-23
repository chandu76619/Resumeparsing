package com.resume.controller;

import com.resume.Authentication.MicrosoftAuthService;
import com.resume.Authentication.MicrosoftGraphService;
import com.resume.Authentication.MicrosoftTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Mock
    private MicrosoftAuthService authService;

    @Mock
    private MicrosoftTokenService tokenService;

    @Mock
    private MicrosoftGraphService graphService;

    @InjectMocks
    private AuthController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // --------------------- Login ---------------------
    @Test
    void testLogin() {
        when(authService.getAuthorizationUrl()).thenReturn("http://login.url");

        ResponseEntity<String> response = controller.login();

        assertEquals("http://login.url", response.getBody());
        verify(authService, times(1)).getAuthorizationUrl();
    }

    // --------------------- Callback ---------------------
    @Test
    void testCallback_Success() {
        Map<String, Object> mockTokens = Map.of(
                "access_token", "access123",
                "refresh_token", "refresh123",
                "expires_in", 3600
        );
        when(tokenService.getToken("code123")).thenReturn(mockTokens);

        ResponseEntity<?> response = controller.callback("code123");

        assertEquals(mockTokens, response.getBody());
        assertEquals("access123", AuthController.getSavedAccessToken());
        assertEquals("refresh123", AuthController.getSavedRefreshToken());
        assertNotNull(AuthController.getTokenExpiryTime());
    }

    // --------------------- Subscribe ---------------------
    @Test
    void testSubscribe_Success() {
        Map<String, Object> requestBody = Map.of("changeType", "created");
        Map<String, Object> graphResponse = Map.of("id", "sub123");

        when(graphService.createSubscription("access123", requestBody)).thenReturn(graphResponse);

        ResponseEntity<?> response = controller.subscribe("Bearer access123", requestBody);

        assertEquals(graphResponse, response.getBody());
        verify(graphService, times(1)).createSubscription("access123", requestBody);
    }

    @Test
    void testSubscribe_ExceptionHandled() {
        Map<String, Object> requestBody = Map.of();
        when(graphService.createSubscription(anyString(), anyMap()))
                .thenThrow(new RuntimeException("Failed"));

        ResponseEntity<?> response = controller.subscribe("Bearer access123", requestBody);

        assertEquals(500, response.getStatusCodeValue());
        assertTrue(response.getBody().toString().contains("Failed"));
        verify(graphService, times(1)).createSubscription(anyString(), anyMap());
    }

    // --------------------- Get Subscriptions ---------------------
    @Test
    void testGetSubscriptions() {
        Map<String, Object> mockSubs = Map.of("sub1", "data");
        when(graphService.getSubscriptions("access123")).thenReturn(mockSubs);

        ResponseEntity<Map<String, Object>> response = controller.getSubscriptions("access123");

        assertEquals(mockSubs, response.getBody());
        verify(graphService, times(1)).getSubscriptions("access123");
    }

    // --------------------- Delete Subscription ---------------------
    @Test
    void testDeleteSubscription() {
        doNothing().when(graphService).deleteSubscription("access123", "sub123");

        ResponseEntity<String> response = controller.deleteSubscription("access123", "sub123");

        assertEquals("Subscription deleted: sub123", response.getBody());
        verify(graphService, times(1)).deleteSubscription("access123", "sub123");
    }
}
