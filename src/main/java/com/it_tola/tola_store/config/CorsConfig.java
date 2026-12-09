package com.it_tola.tola_store.config;

import com.it_tola.tola_store.config.property.CorsProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableWebMvc
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private final CorsProperties corsProperties;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        List<String> origins = corsProperties.getAllowedOrigins();
        if (origins != null) {
            // Disallow wildcard origin when credentials are supported
            List<String> trustedOrigins = origins.stream()
                    .filter(origin -> origin != null && !origin.isBlank() && !origin.trim().equals("*"))
                    .map(String::trim)
                    .toList();
            config.setAllowedOrigins(trustedOrigins);
        }

        config.setAllowedMethods(corsProperties.getAllowedMethods() != null
                ? corsProperties.getAllowedMethods()
                : List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));

        List<String> headers = corsProperties.getAllowedHeaders();
        if (headers == null || headers.isEmpty() || headers.contains("*")) {
            config.setAllowedHeaders(List.of(
                    "Authorization",
                    "Content-Type",
                    "X-Requested-With",
                    "Accept",
                    "Origin",
                    "Access-Control-Request-Method",
                    "Access-Control-Request-Headers",
                    "X-XSRF-TOKEN",
                    "X-CSRF-TOKEN",
                    "X-Device-Name",
                    "Device-Name"
            ));
        } else {
            config.setAllowedHeaders(headers);
        }

        config.setAllowCredentials(corsProperties.isAllowCredentials());
        config.setMaxAge(corsProperties.getMaxAge() != null ? corsProperties.getMaxAge() : 3600L);
        config.setExposedHeaders(List.of("Set-Cookie", "X-XSRF-TOKEN"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
