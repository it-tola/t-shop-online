package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.common.entity.AuditLog;
import com.it_tola.tola_store.data.MultipleResponse;
import com.it_tola.tola_store.service.serviceImpl.AuditServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditServiceImpl auditService;

    /**
     * Retrieve audit logs of the currently authenticated user ("my audit")
     */
    @GetMapping("/me")
    public ResponseEntity<MultipleResponse<AuditLog>> getMyAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<AuditLog> auditLogs = auditService.getMyAuditLogs(pageable);
        return ResponseEntity.ok(
                MultipleResponse.success("Retrieved my audit logs successfully", auditLogs)
        );
    }

    /**
     * Retrieve all audit logs (for admin/monitoring)
     */
    @GetMapping
    public ResponseEntity<MultipleResponse<AuditLog>> getAllAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<AuditLog> auditLogs = auditService.getAllAuditLogs(pageable);
        return ResponseEntity.ok(
                MultipleResponse.success("Retrieved audit logs successfully", auditLogs)
        );
    }

    /**
     * Filter audit logs by module name
     */
    @GetMapping("/module/{module}")
    public ResponseEntity<MultipleResponse<AuditLog>> getAuditLogsByModule(
            @PathVariable String module,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<AuditLog> auditLogs = auditService.getAuditLogsByModule(module, pageable);
        return ResponseEntity.ok(
                MultipleResponse.success("Retrieved audit logs for module " + module, auditLogs)
        );
    }
}
