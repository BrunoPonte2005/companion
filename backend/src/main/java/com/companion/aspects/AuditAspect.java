package com.companion.aspects;

import com.companion.services.AuditLogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * POA: auditoria das ações sensíveis. Todo método com {@link Audited} é
 * interceptado e gera um registro em audit_logs com quem fez, a ação, o item,
 * os dados enviados, o resultado e o tempo, sem nenhum código de auditoria
 * dentro dos controllers.
 *
 * Também grava quando a ação falha (ex.: 403 ou 404), o que ajuda a
 * perceber tentativas indevidas. Se a gravação da auditoria der erro, a ação
 * em si não é afetada.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);

    private final AuditLogService auditLogService;

    public AuditAspect(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Around("@annotation(audited)")
    public Object audit(ProceedingJoinPoint joinPoint, Audited audited) throws Throwable {
        Long actorId = currentUserId();
        Object[] args = joinPoint.getArgs();
        Long targetId = firstLong(args);
        String details = summarize(args, targetId);
        String targetUsername = targetUsername(audited, targetId);
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            save(audited, actorId, targetId, targetUsername, details, true, null, start);
            return result;
        } catch (Throwable error) {
            save(audited, actorId, targetId, targetUsername, details, false,
                    error.getClass().getSimpleName() + ": " + error.getMessage(), start);
            throw error;
        }
    }

    /** Lido antes da ação, porque excluir a conta anonimiza o username. */
    private String targetUsername(Audited audited, Long targetId) {
        try {
            return auditLogService.targetUsername(audited.target(), targetId);
        } catch (RuntimeException exception) {
            log.warn("Não foi possível ler o usuário alvo de {}", audited.action(), exception);
            return null;
        }
    }

    private void save(Audited audited, Long actorId, Long targetId, String targetUsername, String details,
                      boolean success, String error, long start) {
        long durationMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Auditoria: usuário {} {} {} {}{} ({})", actorId, audited.action(),
                audited.target().isBlank() ? "" : audited.target(), targetId == null ? "" : targetId,
                targetUsername == null ? "" : " @" + targetUsername, success ? "ok" : "falhou");
        try {
            auditLogService.record(actorId, audited.action(), audited.target(), targetId, targetUsername,
                    details, success, error, durationMs);
        } catch (RuntimeException exception) {
            log.error("Não foi possível gravar a auditoria de {}", audited.action(), exception);
        }
    }

    private static Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return null;
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Long firstLong(Object[] args) {
        for (Object arg : args) {
            if (arg instanceof Long id) return id;
        }
        return null;
    }

    /** Os demais dados da ação (corpo da requisição, filtros), em texto curto. */
    private static String summarize(Object[] args, Long targetId) {
        List<String> parts = new ArrayList<>();
        boolean skippedTarget = false;
        for (Object arg : args) {
            if (arg == null) continue;
            if (!skippedTarget && arg instanceof Long && arg.equals(targetId)) {
                skippedTarget = true;
                continue;
            }
            if (arg instanceof Record || arg instanceof Enum<?> || arg instanceof CharSequence
                    || arg instanceof Number || arg instanceof Boolean) {
                parts.add(arg.toString());
            }
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
    }
}
