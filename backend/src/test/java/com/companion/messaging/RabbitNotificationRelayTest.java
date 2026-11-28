package com.companion.messaging;

import com.companion.enums.NotificationType;
import com.companion.services.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class RabbitNotificationRelayTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final NotificationService notificationService = mock(NotificationService.class);
    private final RabbitNotificationRelay relay = new RabbitNotificationRelay(rabbitTemplate, notificationService);
    private final NotificationEvent event = NotificationEvent.of(NotificationType.POST_LIKED, 1L, 2L, 10L, null);

    @Test
    void publishesToTheEventsExchangeWithTheTypeRoutingKey() {
        relay.publish(event);

        verify(rabbitTemplate).convertAndSend(RabbitMessagingConfig.EXCHANGE, "post.liked", (Object) event);
        verify(notificationService, never()).handle(any());
    }

    @Test
    void createsTheNotificationDirectlyWhenTheBrokerIsDown() {
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(eq(RabbitMessagingConfig.EXCHANGE), anyString(), any(Object.class));

        relay.publish(event);

        verify(notificationService).handle(event);
    }

    @Test
    void eventTravelsAsJsonAndComesBackEqual() {
        var converter = new RabbitMessagingConfig().jsonMessageConverter();
        var message = converter.toMessage(event, new org.springframework.amqp.core.MessageProperties());

        org.junit.jupiter.api.Assertions.assertTrue(new String(message.getBody()).contains("\"type\":\"POST_LIKED\""));
        org.junit.jupiter.api.Assertions.assertEquals(event, converter.fromMessage(message));
    }

    @Test
    void consumerHandsTheEventToTheService() {
        new NotificationConsumer(notificationService).onEvent(event);

        verify(notificationService).handle(event);
    }
}
