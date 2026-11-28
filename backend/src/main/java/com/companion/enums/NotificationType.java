package com.companion.enums;

/**
 * Tipos de notificação. Cada um é publicado no RabbitMQ com a sua routing key
 * (ex.: "post.answered"), para que outros consumidores possam escolher só os
 * eventos que interessam.
 */
public enum NotificationType {
    /** Alguém respondeu uma dúvida sua. */
    POST_ANSWERED("post.answered"),
    /** Alguém comentou dentro de uma resposta sua. */
    REPLY_COMMENTED("reply.commented"),
    /** Alguém curtiu uma dúvida sua. */
    POST_LIKED("post.liked"),
    /** Alguém começou a seguir você. */
    USER_FOLLOWED("user.followed");

    private final String routingKey;

    NotificationType(String routingKey) {
        this.routingKey = routingKey;
    }

    public String routingKey() {
        return routingKey;
    }
}
