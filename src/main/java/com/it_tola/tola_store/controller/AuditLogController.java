package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.data.MultipleResponse;
import com.it_tola.tola_store.dto.response.AuditLogResponseDto;
import com.it_tola.tola_store.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("code")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<MultipleResponse<AuditLogResponseDto>> getAll(Pageable pageable) {
        Page<AuditLogResponseDto> all = auditLogService.getAll(pageable);
        return ResponseEntity.ok(MultipleResponse.success("Get Data Successfully", all));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponseDto> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(auditLogService.getById(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<MultipleResponse<AuditLogResponseDto>> getByUserId(@PathVariable UUID userId, Pageable pageable) {
        Page<AuditLogResponseDto> auditByUser = auditLogService.getByUserId(userId, pageable);
        return ResponseEntity.ok(MultipleResponse.success("Audit is retrievd successfully",auditByUser));
    }

    @GetMapping("/module/{module}")
    public ResponseEntity<Page<AuditLogResponseDto>> getByModule(
            @PathVariable String module, Pageable pageable) {
        return ResponseEntity.ok(auditLogService.getByModule(module, pageable));
    }
}