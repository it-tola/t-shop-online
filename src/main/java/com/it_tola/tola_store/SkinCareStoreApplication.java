package com.it_tola.tola_store;

import com.it_tola.tola_store.config.property.LlamaProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties(LlamaProperties.class)
@ConfigurationPropertiesScan
public class SkinCareStoreApplication {

	static void main(String[] args) {

		SpringApplication.run(SkinCareStoreApplication.class, args);
	}

}
