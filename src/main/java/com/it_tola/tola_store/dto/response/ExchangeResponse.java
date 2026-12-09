package com.it_tola.tola_store.dto.response;

import java.util.Map;

public record ExchangeResponse(
        Map<String, Double> rates
) {}