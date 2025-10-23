package com.resume.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

class WebClientConfigTest {

    private final WebClientConfig config = new WebClientConfig();

    @Test
    void testWebClientBeanCreation() {
        WebClient client = config.webClient(WebClient.builder());
        assertThat(client).isNotNull();
    }
}
