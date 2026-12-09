package com.it_tola.tola_store.dto.response;

import com.it_tola.tola_store.common.enums.AuditActions;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponseDto {
    private UUID id;
    private AuditActions auditActions;
    private UUID userId;
    private String userName;
    private String module;
    private String description;
    private UUID entityId;
    private String newData;
    private String oldData;
    private LocalDateTime createdAt;
}