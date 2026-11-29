package com.companion.services;

import com.companion.dtos.admin.AuditLogResponseDTO;
import com.companion.dtos.common.PageResponse;
import com.companion.entities.AuditLog;
import com.companion.entities.User;
import com.companion.repositories.AuditLogRepository;
import com.companion.repositories.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;
    private final UserRepository userRepository;
    private final UserService userService;

    public AuditLogService(AuditLogRepository repository, UserRepository userRepository, UserService userService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    /**
     * Grava um registro. Transação própria: fica salvo mesmo quando a ação
     * auditada falhou e teve a transação desfeita.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long actorId, String action, String targetType, Long targetId, String details,
                       boolean success, String error, long durationMs) {
        User actor = actorId == null ? null : userRepository.findById(actorId).orElse(null);
        repository.save(new AuditLog(actor, action, emptyToNull(targetType), targetId,
                truncate(details, 500), success, truncate(error, 255), durationMs));
    }

    /** Só para administração (a rota fica em /api/admin). Mais recentes primeiro. */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponseDTO> list(int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 50),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.from(repository.findPage(pageable).map(this::toResponse));
    }

    private AuditLogResponseDTO toResponse(AuditLog log) {
        return new AuditLogResponseDTO(log.getId(),
                log.getActor() == null ? null : userService.toSummary(log.getActor()),
                log.getAction(), log.getTargetType(), log.getTargetId(), log.getDetails(),
                log.isSuccess(), log.getError(), log.getDurationMs(), log.getCreatedAt());
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max - 1) + "…";
    }
}
