package com.resume.Authentication;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
@Service
public class MicrosoftGraphService {

    //private final RestTemplate restTemplate = new RestTemplate();
	private final RestTemplate restTemplate;
    @Value("${graph.notification-url}")
    private String notificationUrl;
    @Value("${graph.expirationDateTime-url}")
private String expirationDateTime;
    public MicrosoftGraphService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
    
   /* public Map<String, Object> createSubscription(String accessToken) {
        String url = "https://graph.microsoft.com/v1.0/subscriptions";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("changeType", "created");
        body.put("notificationUrl", notificationUrl);
        body.put("resource", "/me/messages");
        body.put("expirationDateTime", expirationDateTime);
        body.put("clientState", "secretClientValue");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
        return response.getBody();
    }*/
    //createSubscription
    public Map<String, Object> createSubscription(String accessToken, Map<String, Object> requestBody) {
        String url = "https://graph.microsoft.com/v1.0/subscriptions";

        try {
            // ✅ Set headers
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            // ✅ Wrap request body received from Postman
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // ✅ Make POST request to Microsoft Graph
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);

            // ✅ Return the Graph response
            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Subscription created successfully.");
                return response.getBody();
            } else {
                System.err.println("⚠️ Subscription creation failed. Status: " + response.getStatusCode());
                return Map.of("error", "Failed to create subscription", "status", response.getStatusCode());
            }
        } catch (Exception ex) {
            System.err.println("❌ Exception while creating subscription: " + ex.getMessage());
            ex.printStackTrace();
            return Map.of("error", ex.getMessage());
        }
    }

 // Get all subscriptions
    public Map<String, Object> getSubscriptions(String accessToken) {
        String url = "https://graph.microsoft.com/v1.0/subscriptions";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return response.getBody();
        } catch (HttpClientErrorException ex) {
            System.err.println("❌ Exception while fetching subscriptions: " + ex.getMessage());
            return Map.of("error", "Failed to fetch subscriptions: " + ex.getStatusCode());
        } catch (Exception ex) {
            System.err.println("❌ Unexpected exception: " + ex.getMessage());
            return Map.of("error", ex.getMessage());
        }
    }

    //Delete the subscription
    public void deleteSubscription(String accessToken, String subscriptionId) {
        String url = "https://graph.microsoft.com/v1.0/subscriptions/" + subscriptionId;

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        restTemplate.exchange(url, HttpMethod.DELETE, entity, Void.class);
    }

}
