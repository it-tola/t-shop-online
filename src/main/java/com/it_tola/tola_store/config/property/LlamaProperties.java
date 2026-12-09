package com.it_tola.tola_store.config.property;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Data
@ConfigurationProperties(prefix = "llm")
public class LlamaProperties {
    private boolean enabled = true;
    private String baseUrl;
    private String model;
    private String apiKey;
    private Duration timeout;
}