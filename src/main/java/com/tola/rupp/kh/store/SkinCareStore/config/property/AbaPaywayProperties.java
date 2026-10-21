package com.tola.rupp.kh.store.SkinCareStore.config.property;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payway")
public record AbaPaywayProperties(
        String merchantId,
        String apiKey,
        String baseUrl,
        String returnUrl,
        String cancelUrl,
        String callbackUrl,
        String continueSuccessUrl) {
}
