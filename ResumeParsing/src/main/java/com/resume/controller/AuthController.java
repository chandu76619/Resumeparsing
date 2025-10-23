package com.resume.controller;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.resume.Authentication.MicrosoftAuthService;
import com.resume.Authentication.MicrosoftGraphService;
import com.resume.Authentication.MicrosoftTokenService;

import java.time.Instant;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MicrosoftAuthService authService;
    private final MicrosoftTokenService tokenService;
    private final MicrosoftGraphService graphService;

    public AuthController(MicrosoftAuthService authService, MicrosoftTokenService tokenService, MicrosoftGraphService graphService) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.graphService = graphService;
    }
    private static String savedAccessToken;
    private static String savedRefreshToken;
    private static Instant tokenExpiryTime;

    @GetMapping("/login")
    public ResponseEntity<String> login() {
        return ResponseEntity.ok(authService.getAuthorizationUrl());
    }

    @GetMapping("/callback")
    public ResponseEntity<?> callback(@RequestParam("code") String code) {
        Map<String, Object> tokens = tokenService.getToken(code);
        // Save tokens and expiry time
        savedAccessToken = (String) tokens.get("access_token");
        savedRefreshToken = (String) tokens.get("refresh_token");
        tokenExpiryTime = Instant.now().plusSeconds((Integer) tokens.get("expires_in"));

        return ResponseEntity.ok(tokens);
    }
/*
    @PostMapping("/subscribe")
    public ResponseEntity<?> subscribe(@RequestHeader("Authorization") String bearerToken) {
        String accessToken = bearerToken.replace("Bearer ", "");
        Map<String, Object> sub = graphService.createSubscription(accessToken);
        return ResponseEntity.ok(sub);
    }*/
    @PostMapping("/subscribe")
    public ResponseEntity<?> subscribe(
            @RequestHeader("Authorization") String bearerToken,
            @RequestBody Map<String, Object> requestBody) {

        try {
            // ✅ Extract access token
            String accessToken = bearerToken.replace("Bearer ", "").trim();

            // ✅ Call service to create subscription using body from Postman
            Map<String, Object> response = graphService.createSubscription(accessToken, requestBody);

            // ✅ Return success response
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            // ✅ Handle errors cleanly
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

 // --- Static getters/setters for other components ---
    public static String getSavedAccessToken() {
        return savedAccessToken;
    }

    public static void setSavedAccessToken(String token) {
        savedAccessToken = token;
    }

    public static String getSavedRefreshToken() {
        return savedRefreshToken;
    }

    public static void setSavedRefreshToken(String token) {
        savedRefreshToken = token;
    }

    public static Instant getTokenExpiryTime() {
        return tokenExpiryTime;
    }

    public static void setTokenExpiryTime(Instant expiryTime) {
        tokenExpiryTime = expiryTime;
    }
    //get all subscriptions
    @GetMapping("/subscriptions")
    public ResponseEntity<Map<String, Object>> getSubscriptions(@RequestParam String accessToken) {
        Map<String, Object> subscriptions = graphService.getSubscriptions(accessToken);
        return ResponseEntity.ok(subscriptions);
    }
 // Delete a subscription by ID
    @DeleteMapping("/subscriptions/{id}")
    public ResponseEntity<String> deleteSubscription(@RequestParam String accessToken, @PathVariable String id) {
        graphService.deleteSubscription(accessToken, id);
        return ResponseEntity.ok("Subscription deleted: " + id);
    }
}
