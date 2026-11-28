package com.companion.messaging;

import com.companion.services.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Produtor: manda cada evento para o RabbitMQ.
 *
 * - Só depois do commit: se a curtida/resposta não for salva, nada é publicado.
 * - Em outra thread (@Async): quem curtiu não espera o RabbitMQ responder.
 * - Se o RabbitMQ estiver fora do ar, a notificação é criada direto, para o
 *   usuário não perder o aviso.
 */
@Component
@ConditionalOnProperty(name = "companion.messaging.enabled", havingValue = "true")
public class RabbitNotificationRelay {

    private static final Logger log = LoggerFactory.getLogger(RabbitNotificationRelay.class);

    private final RabbitTemplate rabbitTemplate;
    private final NotificationService notificationService;

    public RabbitNotificationRelay(RabbitTemplate rabbitTemplate, NotificationService notificationService) {
        this.rabbitTemplate = rabbitTemplate;
        this.notificationService = notificationService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publish(NotificationEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMessagingConfig.EXCHANGE, event.type().routingKey(), event);
            log.debug("Evento {} publicado em {}", event.eventId(), event.type().routingKey());
        } catch (AmqpException exception) {
            log.warn("RabbitMQ indisponível ({}); criando a notificação {} direto",
                    exception.getMessage(), event.eventId());
            try {
                notificationService.handle(event);
            } catch (RuntimeException fallbackError) {
                log.error("Não foi possível criar a notificação {}", event.eventId(), fallbackError);
            }
        }
    }
}
