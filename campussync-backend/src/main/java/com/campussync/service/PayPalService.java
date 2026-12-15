package com.campussync.service;

import com.campussync.config.PayPalConfig;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Handles PayPal Sandbox OAuth 2.0 authentication and currency conversion helpers.
 */
@Service
public class PayPalService {

    private static final long TOKEN_REFRESH_BUFFER_SECONDS = 60L;
    private static final BigDecimal MINIMUM_PAYPAL_USD = new BigDecimal("0.01");

    private final PayPalConfig payPalConfig;
    private final RestClient payPalRestClient;

    private String cachedAccessToken;
    private Instant tokenExpiresAt;

    public PayPalService(
            PayPalConfig payPalConfig,
            @Qualifier("payPalRestClient") RestClient payPalRestClient) {
        this.payPalConfig = payPalConfig;
        this.payPalRestClient = payPalRestClient;
    }

    /**
     * Returns a valid PayPal OAuth 2.0 bearer access token, refreshing when expired or near expiry.
     */
    public synchronized String getAccessToken() {
        if (cachedAccessToken != null
                && tokenExpiresAt != null
                && Instant.now().isBefore(tokenExpiresAt)) {
            return cachedAccessToken;
        }

        validateCredentials();

        MultiValueMap<String, String> formBody = new LinkedMultiValueMap<>();
        formBody.add("grant_type", "client_credentials");

        PayPalTokenResponse response;
        try {
            response = payPalRestClient.post()
                    .uri("/v1/oauth2/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBasicAuth(
                            payPalConfig.getClientId(),
                            payPalConfig.getClientSecret()
                    ))
                    .body(formBody)
                    .retrieve()
                    .body(PayPalTokenResponse.class);
        } catch (RestClientException ex) {
            throw new IllegalStateException(
                    "Failed to obtain PayPal OAuth access token: " + ex.getMessage(),
                    ex
            );
        }

        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()) {
            throw new IllegalStateException(
                    "PayPal OAuth response did not include an access token"
            );
        }

        long expiresIn = response.expiresIn() != null ? response.expiresIn() : 300L;
        long effectiveTtl = Math.max(expiresIn - TOKEN_REFRESH_BUFFER_SECONDS, 30L);

        this.cachedAccessToken = response.accessToken();
        this.tokenExpiresAt = Instant.now().plusSeconds(effectiveTtl);
        return this.cachedAccessToken;
    }

    /**
     * Converts an INR fee amount to USD for PayPal Sandbox testing using the configured rate.
     */
    public BigDecimal convertInrToUsd(BigDecimal inrAmount) {
        if (inrAmount == null || inrAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "INR amount must be positive for PayPal conversion"
            );
        }

        BigDecimal rate = payPalConfig.getInrToUsdRate();
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Configured PayPal INR-to-USD exchange rate must be positive"
            );
        }

        BigDecimal converted = inrAmount.multiply(rate)
                .setScale(2, RoundingMode.HALF_UP);

        return converted.compareTo(MINIMUM_PAYPAL_USD) < 0
                ? MINIMUM_PAYPAL_USD
                : converted;
    }

    private void validateCredentials() {
        if (payPalConfig.getClientId() == null
                || payPalConfig.getClientId().isBlank()
                || payPalConfig.getClientSecret() == null
                || payPalConfig.getClientSecret().isBlank()) {
            throw new IllegalStateException(
                    "PayPal Sandbox credentials (PAYPAL_CLIENT_ID / PAYPAL_CLIENT_SECRET) are not configured"
            );
        }
    }

    private record PayPalTokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") Long expiresIn
    ) {}
}
