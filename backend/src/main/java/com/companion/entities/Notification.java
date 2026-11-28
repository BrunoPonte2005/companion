package com.companion.entities;

import com.companion.enums.NotificationType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Aviso para um usuário: alguém respondeu, comentou, curtiu ou passou a segui-lo. */
@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(name = "uk_notifications_event", columnNames = "event_id"),
        indexes = {
                @Index(name = "idx_notifications_recipient_created", columnList = "recipient_id,created_at"),
                @Index(name = "idx_notifications_recipient_read", columnList = "recipient_id,read_at")
        })
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id do evento que gerou a notificação (evita duplicar se a mensagem chegar duas vezes). */
    @Column(name = "event_id", nullable = false, length = 36, updatable = false)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private NotificationType type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false, foreignKey = @ForeignKey(name = "fk_notifications_recipient"))
    private User recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_notifications_actor"))
    private User actor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", foreignKey = @ForeignKey(name = "fk_notifications_post"))
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_id", foreignKey = @ForeignKey(name = "fk_notifications_reply"))
    private PostComment reply;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    protected Notification() { }

    public Notification(String eventId, NotificationType type, User recipient, User actor, Post post, PostComment reply) {
        this.eventId = eventId;
        this.type = type;
        this.recipient = recipient;
        this.actor = actor;
        this.post = post;
        this.reply = reply;
    }

    @PrePersist private void prePersist() { createdAt = LocalDateTime.now(); }

    public void markRead() { if (readAt == null) readAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public NotificationType getType() { return type; }
    public User getRecipient() { return recipient; }
    public User getActor() { return actor; }
    public Post getPost() { return post; }
    public PostComment getReply() { return reply; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReadAt() { return readAt; }
    public boolean isRead() { return readAt != null; }
}
