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

import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuditLogService {

    /** Valor de @Audited(target) para ações sobre usuários. */
    public static final String USER_TARGET = "USUARIO";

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
    public void record(Long actorId, String action, String targetType, Long targetId, String targetUsername,
                       String details, boolean success, String error, long durationMs) {
        User actor = actorId == null ? null : userRepository.findById(actorId).orElse(null);
        repository.save(new AuditLog(actor, action, emptyToNull(targetType), targetId, targetUsername,
                truncate(details, 500), success, truncate(error, 255), durationMs));
    }

    /**
     * O @ atual do usuário alvo, lido antes da ação (que pode excluir a conta
     * e anonimizar o username). null quando o alvo não é um usuário.
     */
    @Transactional(readOnly = true)
    public String targetUsername(String targetType, Long targetId) {
        if (!USER_TARGET.equals(targetType) || targetId == null) return null;
        return userRepository.findById(targetId).map(User::getUsername).orElse(null);
    }

    /** Só para administração (a rota fica em /api/admin). Mais recentes primeiro. */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponseDTO> list(int page, int size) {
        var pageable = PageRequest.of(page, Math.min(size, 50),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        var logs = repository.findPage(pageable);
        // Registros de antes de guardar o @ usam o @ atual do usuário.
        var missing = logs.stream()
                .filter(log -> USER_TARGET.equals(log.getTargetType()) && log.getTargetId() != null
                        && log.getTargetUsername() == null)
                .map(AuditLog::getTargetId)
                .collect(Collectors.toSet());
        Map<Long, String> currentUsernames = missing.isEmpty() ? Map.of()
                : userRepository.findAllById(missing).stream()
                        .filter(user -> user.getUsername() != null)
                        .collect(Collectors.toMap(User::getId, User::getUsername));
        return PageResponse.from(logs.map(log -> toResponse(log, currentUsernames)));
    }

    private AuditLogResponseDTO toResponse(AuditLog log, Map<Long, String> currentUsernames) {
        String targetUsername = log.getTargetUsername() != null ? log.getTargetUsername()
                : USER_TARGET.equals(log.getTargetType()) ? currentUsernames.get(log.getTargetId()) : null;
        return new AuditLogResponseDTO(log.getId(),
                log.getActor() == null ? null : userService.toSummary(log.getActor()),
                log.getAction(), log.getTargetType(), log.getTargetId(), targetUsername, log.getDetails(),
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
