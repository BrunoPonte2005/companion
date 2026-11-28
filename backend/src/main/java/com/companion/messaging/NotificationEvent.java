package com.companion.messaging;

import com.companion.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento de domínio que vira notificação. Viaja como JSON pelo RabbitMQ, por
 * isso só leva identificadores: o consumidor busca o resto no banco.
 *
 * O eventId torna o consumo idempotente: se o RabbitMQ entregar a mesma
 * mensagem duas vezes, só uma notificação é criada.
 *
 * @param postId  dúvida envolvida (null em USER_FOLLOWED)
 * @param replyId resposta envolvida (só em POST_ANSWERED e REPLY_COMMENTED)
 */
public record NotificationEvent(
        UUID eventId,
        NotificationType type,
        Long recipientId,
        Long actorId,
        Long postId,
        Long replyId,
        Instant occurredAt
) {
    public static NotificationEvent of(NotificationType type, Long recipientId, Long actorId,
                                       Long postId, Long replyId) {
        return new NotificationEvent(UUID.randomUUID(), type, recipientId, actorId, postId, replyId, Instant.now());
    }
}
