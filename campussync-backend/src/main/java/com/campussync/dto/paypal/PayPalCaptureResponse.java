package com.campussync.dto.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalCaptureResponse(
        String id,
        String status,
        List<PurchaseUnit> purchase_units
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PurchaseUnit(
            Payments payments
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payments(
            List<Capture> captures
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Capture(
            String id,
            String status,
            Amount amount
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Amount(
            String currency_code,
            String value
    ) {
    }
}
