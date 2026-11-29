package com.companion.dtos.admin;

import com.companion.dtos.user.UserSummaryResponseDTO;

import java.time.LocalDateTime;

/** Um registro da auditoria, para a aba Auditoria do painel admin. */
public record AuditLogResponseDTO(
        Long id,
        UserSummaryResponseDTO actor,
        String action,
        String targetType,
        Long targetId,
        String targetUsername,
        String details,
        boolean success,
        String error,
        long durationMs,
        LocalDateTime createdAt
) {
}
