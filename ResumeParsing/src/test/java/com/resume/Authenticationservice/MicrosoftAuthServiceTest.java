package com.resume.Authenticationservice;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.resume.Authentication.MicrosoftAuthService;

import static org.junit.jupiter.api.Assertions.*;

class MicrosoftAuthServiceTest {

    private MicrosoftAuthService microsoftAuthService;

    @BeforeEach
    void setUp() throws Exception {
        microsoftAuthService = new MicrosoftAuthService();

        // Inject @Value fields manually via reflection
        java.lang.reflect.Field clientIdField = MicrosoftAuthService.class.getDeclaredField("clientId");
        clientIdField.setAccessible(true);
        clientIdField.set(microsoftAuthService, "test-client-id");

        java.lang.reflect.Field tenantIdField = MicrosoftAuthService.class.getDeclaredField("tenantId");
        tenantIdField.setAccessible(true);
        tenantIdField.set(microsoftAuthService, "test-tenant-id");

        java.lang.reflect.Field redirectUriField = MicrosoftAuthService.class.getDeclaredField("redirectUri");
        redirectUriField.setAccessible(true);
        redirectUriField.set(microsoftAuthService, "https://example.com/redirect");
    }

    @Test
    void testGetAuthorizationUrl_Success() {
        // Act
        String url = microsoftAuthService.getAuthorizationUrl();

        // Assert
        assertNotNull(url);
        assertTrue(url.contains("https://login.microsoftonline.com/test-tenant-id/oauth2/v2.0/authorize"));
        assertTrue(url.contains("client_id=test-client-id"));
        assertTrue(url.contains("redirect_uri=https://example.com/redirect"));
        assertTrue(url.contains("response_type=code"));
        assertTrue(url.contains("scope=https://graph.microsoft.com/.default"));
        assertTrue(url.contains("state=12345"));
    }

    @Test
    void testGetAuthorizationUrl_ContainsCorrectBaseUrl() {
        String url = microsoftAuthService.getAuthorizationUrl();
        assertTrue(url.startsWith("https://login.microsoftonline.com/test-tenant-id/oauth2/v2.0/authorize"));
    }

    @Test
    void testGetAuthorizationUrl_NoNullValues() {
        String url = microsoftAuthService.getAuthorizationUrl();
        assertFalse(url.contains("null"), "URL should not contain null values");
    }
}
