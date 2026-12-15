package com.campussync.dto.paypal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderRequest(

        String intent,

        @JsonProperty("purchase_units")
        List<PurchaseUnit> purchaseUnits,

        @JsonProperty("application_context")
        ApplicationContext applicationContext

) {

    public record PurchaseUnit(

            @JsonProperty("reference_id")
            String referenceId,

            @JsonProperty("custom_id")
            String customId,

            Amount amount

    ) {
    }

    public record Amount(

            @JsonProperty("currency_code")
            String currencyCode,

            String value

    ) {
    }

    public record ApplicationContext(

            @JsonProperty("return_url")
            String returnUrl,

            @JsonProperty("cancel_url")
            String cancelUrl,

            @JsonProperty("user_action")
            String userAction

    ) {
    }
}
