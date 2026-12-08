package com.tola.rupp.kh.store.SkinCareStore.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayWayQrPurchaseResponse(

        UUID orderId,

        String tranId,

        @JsonProperty("qr_string")
        @JsonAlias({"qrString"})
        String qrString,

        @JsonProperty("abapay_deeplink")
        @JsonAlias({"abapayDeeplink"})
        String abapayDeeplink,

        @JsonProperty("checkout_qr_url")
        @JsonAlias({"checkoutQrUrl"})
        String checkoutQrUrl,

        @JsonProperty("qr_image")
        @JsonAlias({"qrImage"})
        String qrImage,

        @JsonProperty("status")
        Status status
) {
    public PayWayQrPurchaseResponse(
            UUID orderId,
            String tranId,
            String qrString,
            String abapayDeeplink,
            String checkoutQrUrl,
            Status status
    ) {
        this(orderId, tranId, qrString, abapayDeeplink, checkoutQrUrl, null, status);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Status(
            String code,
            String message
    ) {}
}