package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.dto.response.ExchangeResponse;
import com.it_tola.tola_store.infrastructure.ExchangeMoneyInfrastructure;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

@Service
public class ExchangeRateService {

    private final RestClient restClient = RestClient.create();

    public Double getUsdToKhrRate() {
        ExchangeResponse response = restClient
                .get()
                .uri(ExchangeMoneyInfrastructure.MONEY_EXCHANGE_URL)
                .retrieve()
                .body(ExchangeResponse.class);
        assert response != null;
        return response.rates().get("KHR");
    }

    public BigDecimal convertUsdToKhr(BigDecimal amountUsd) {

        Double rate = getUsdToKhrRate();

        return amountUsd.multiply(BigDecimal.valueOf(rate));
    }
}