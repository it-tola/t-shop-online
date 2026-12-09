package com.it_tola.tola_store.security.session;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminSessionData implements Serializable {
    private String sessionId;
    private UUID userId;
    private String username;
    private String role;
    private String ipAddress;
    private String deviceName;
    private boolean rememberMe;
    private Instant createdAt;
    private Instant lastAccessedAt;
    private Instant expiresAt; // absolute timeout timestamp
}

