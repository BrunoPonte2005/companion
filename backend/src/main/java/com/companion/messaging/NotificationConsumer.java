package com.companion.messaging;

import com.companion.services.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Consumidor: lê a fila de notificações e grava cada aviso no banco. Se falhar,
 * o RabbitMQ tenta de novo (3 vezes, ver application.properties) e depois manda
 * a mensagem para a dead-letter queue.
 */
@Component
@ConditionalOnProperty(name = "companion.messaging.enabled", havingValue = "true")
public class NotificationConsumer {

    private final NotificationService notificationService;

    public NotificationConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitMessagingConfig.NOTIFICATIONS_QUEUE)
    public void onEvent(NotificationEvent event) {
        notificationService.handle(event);
    }
}
