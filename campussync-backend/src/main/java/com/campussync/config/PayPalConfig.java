package com.campussync.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class PayPalConfig {

    @Value("${paypal.base-url}")
    private String baseUrl;

    @Bean
    public RestClient paypalRestClient(RestClient.Builder builder) {

        return builder
                .baseUrl(baseUrl)
                .build();
    }
}
