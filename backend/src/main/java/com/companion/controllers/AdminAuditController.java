package com.companion.controllers;

import com.companion.dtos.admin.AuditLogResponseDTO;
import com.companion.dtos.common.PageResponse;
import com.companion.services.AuditLogService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Registros de auditoria (só ADMIN, pela regra de /api/admin/** no SecurityConfig). */
@Validated
@RestController
@RequestMapping("/api/admin/audit-logs")
public class AdminAuditController {
    private final AuditLogService service;

    public AdminAuditController(AuditLogService service) { this.service = service; }

    @GetMapping
    public PageResponse<AuditLogResponseDTO> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return service.list(page, size);
    }
}
