package com.resume.Authentication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class MicrosoftAuthService {

    @Value("${graph.client-id}")
    private String clientId;

    @Value("${graph.tenant-id}")
    private String tenantId;

    @Value("${graph.redirect-uri}")
    private String redirectUri;

    public String getAuthorizationUrl() {
        return "https://login.microsoftonline.com/" + tenantId + "/oauth2/v2.0/authorize" +
               "?client_id=" + clientId +
               "&response_type=code" +
               "&redirect_uri=" + redirectUri +
               "&response_mode=query" +
               "&scope=https://graph.microsoft.com/.default" +
               "&state=12345";
    }

}
