package com.companion.messaging;

import com.companion.services.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sem RabbitMQ (companion.messaging.enabled=false, o padrão): cria a
 * notificação direto, depois do commit. Assim o app funciona igual em quem
 * roda só o backend e nos testes automatizados.
 */
@Component
@ConditionalOnProperty(name = "companion.messaging.enabled", havingValue = "false", matchIfMissing = true)
public class LocalNotificationRelay {

    private static final Logger log = LoggerFactory.getLogger(LocalNotificationRelay.class);

    private final NotificationService notificationService;

    public LocalNotificationRelay(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void deliver(NotificationEvent event) {
        try {
            notificationService.handle(event);
        } catch (RuntimeException exception) {
            // A ação de quem curtiu/respondeu já foi salva; só o aviso se perde.
            log.error("Não foi possível criar a notificação {}", event.eventId(), exception);
        }
    }
}
