package com.it_tola.tola_store.config.property;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "google.oauth")
public class GoogleProperties {

    private List<String> clientIds;

}