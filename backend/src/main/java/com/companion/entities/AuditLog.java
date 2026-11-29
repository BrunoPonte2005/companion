package com.companion.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Registro de auditoria de uma ação sensível (suspender aluno, excluir
 * conteúdo, exportar dados...). Gravado pelo AuditAspect, inclusive quando a
 * ação falha. Não é alterado nem apagado pelo sistema.
 */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_logs_created", columnList = "created_at"),
        @Index(name = "idx_audit_logs_actor", columnList = "actor_id")
})
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Quem fez a ação (null se não havia ninguém logado). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", foreignKey = @ForeignKey(name = "fk_audit_logs_actor"))
    private User actor;

    @Column(nullable = false, length = 60, updatable = false)
    private String action;

    @Column(name = "target_type", length = 30, updatable = false)
    private String targetType;

    @Column(name = "target_id", updatable = false)
    private Long targetId;

    /**
     * @ do usuário alvo no momento da ação (só quando o alvo é um usuário).
     * Fica guardado porque, se a conta for excluída depois, o username dela
     * é anonimizado.
     */
    @Column(name = "target_username", length = 60, updatable = false)
    private String targetUsername;

    /** Dados enviados na ação, resumidos (ex.: o novo status). */
    @Column(length = 500, updatable = false)
    private String details;

    @Column(nullable = false, updatable = false)
    private boolean success;

    /** Motivo da falha, quando success = false. */
    @Column(length = 255, updatable = false)
    private String error;

    @Column(name = "duration_ms", nullable = false, updatable = false)
    private long durationMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected AuditLog() { }

    public AuditLog(User actor, String action, String targetType, Long targetId, String targetUsername,
                    String details, boolean success, String error, long durationMs) {
        this.actor = actor;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.targetUsername = targetUsername;
        this.details = details;
        this.success = success;
        this.error = error;
        this.durationMs = durationMs;
    }

    @PrePersist private void prePersist() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public User getActor() { return actor; }
    public String getAction() { return action; }
    public String getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public String getTargetUsername() { return targetUsername; }
    public String getDetails() { return details; }
    public boolean isSuccess() { return success; }
    public String getError() { return error; }
    public long getDurationMs() { return durationMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
