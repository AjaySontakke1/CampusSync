package com.campussync.dto.paypal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalOrderResponse(

        String id,

        String status,

        List<Link> links

) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Link(

            String href,

            String rel,

            String method

    ) {
    }

    public String getApprovalUrl() {

        if (links == null) {
            return null;
        }

        return links.stream()
                .filter(link ->
                        "approve".equals(link.rel())
                        || "payer-action".equals(link.rel())
                )
                .map(Link::href)
                .findFirst()
                .orElse(null);
    }
}
