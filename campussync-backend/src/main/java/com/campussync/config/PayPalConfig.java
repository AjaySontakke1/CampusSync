package com.campussync.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * Configuration properties and HTTP client setup for PayPal Sandbox REST integration.
 */
@Configuration
@ConfigurationProperties(prefix = "paypal")
@Getter
@Setter
public class PayPalConfig {

    private String clientId = "";
    private String clientSecret = "";
    private String baseUrl = "https://api-m.sandbox.paypal.com";
    private String currency = "USD";
    private BigDecimal inrToUsdRate = new BigDecimal("0.012");
    private String returnUrl = "http://localhost:5173/exam-payment/success";
    private String cancelUrl = "http://localhost:5173/exam-payment/cancel";

    @Bean(name = "payPalRestClient")
    public RestClient payPalRestClient(RestClient.Builder builder) {
        return builder
                .baseUrl(this.baseUrl)
                .build();
    }
}
