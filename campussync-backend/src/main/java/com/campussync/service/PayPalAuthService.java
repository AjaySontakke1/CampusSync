package com.campussync.service;

import com.campussync.dto.response.PayPalAccessTokenResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PayPalAuthService {

    private final RestClient paypalRestClient;

    @Value("${paypal.client-id}")
    private String clientId;

    @Value("${paypal.client-secret}")
    private String clientSecret;

    public PayPalAuthService(RestClient paypalRestClient) {
        this.paypalRestClient = paypalRestClient;
    }

    public String generateAccessToken() {

        if (clientId == null || clientId.isBlank()
                || clientSecret == null || clientSecret.isBlank()) {

            throw new IllegalStateException(
                    "PayPal Sandbox credentials are not configured"
            );
        }

        PayPalAccessTokenResponse response = paypalRestClient
                .post()
                .uri("/v1/oauth2/token")
                .headers(headers -> {
                    headers.setBasicAuth(clientId, clientSecret);
                    headers.setContentType(
                            MediaType.APPLICATION_FORM_URLENCODED
                    );
                })
                .body("grant_type=client_credentials")
                .retrieve()
                .body(PayPalAccessTokenResponse.class);

        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()) {

            throw new IllegalStateException(
                    "Unable to generate PayPal access token"
            );
        }

        return response.accessToken();
    }
}
