package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.response.AuditLogResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AuditLogService {

    Page<AuditLogResponseDto> getAll(Pageable pageable);

    AuditLogResponseDto getById(UUID id);

    Page<AuditLogResponseDto> getByUserId(UUID userId, Pageable pageable);

    Page<AuditLogResponseDto> getByModule(String module, Pageable pageable);
}