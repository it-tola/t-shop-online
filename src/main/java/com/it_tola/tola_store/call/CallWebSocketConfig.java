package com.it_tola.tola_store.call;

import com.it_tola.tola_store.config.property.CorsProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.List;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class CallWebSocketConfig implements WebSocketConfigurer {
    private final CallSignalingHandler callSignalingHandler;
    private final CallTicketHandshakeInterceptor ticketHandshakeInterceptor;
    private final CallPrincipalHandshakeHandler principalHandshakeHandler;
    private final CorsProperties corsProperties;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        List<String> origins = corsProperties.getAllowedOrigins() == null
                ? List.of()
                : corsProperties.getAllowedOrigins().stream()
                        .filter(origin -> origin != null && !origin.isBlank() && !"*".equals(origin.trim()))
                        .map(String::trim)
                        .toList();

        // Keep this outside /ws/**, which is already the SockJS/STOMP chat endpoint.
        var registration = registry.addHandler(callSignalingHandler, "/call")
                .addInterceptors(ticketHandshakeInterceptor)
                .setHandshakeHandler(principalHandshakeHandler);
        if (!origins.isEmpty()) {
            registration.setAllowedOrigins(origins.toArray(String[]::new));
        }
    }
}
