package com.it_tola.tola_store.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Getter
@Setter
public class BaKongConfig {

    @Value("${bakong.access-token}")
    private String accessToken;

    @Value("${bakong.bank-account-id}")
    private String bankAccountId;

    @Value("${bakong.mobile-number}")
    private String mobileNumber;

    @Value("${bakong.merchant-name}")
    private String merchantName;

    @Value("${bakong.merchant-city}")
    private String merchantCity;
}