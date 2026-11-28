package com.companion.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Estrutura no RabbitMQ (criada sozinha quando o backend conecta):
 *
 * <pre>
 *  services ──publica──▶ exchange "companion.events" (topic)
 *                            │ routing key: post.answered, reply.commented, post.liked, user.followed
 *                            ▼
 *                      fila "companion.notifications" ──▶ NotificationConsumer
 *                            │ falhou 3 vezes
 *                            ▼
 *                      exchange "companion.events.dlx" ──▶ fila "companion.notifications.dlq"
 * </pre>
 *
 * A dead-letter queue guarda as mensagens que não puderam ser processadas,
 * para análise, em vez de tentar para sempre.
 *
 * Só existe com companion.messaging.enabled=true. Sem isso, o backend roda sem
 * RabbitMQ e as notificações são geradas direto ({@link LocalNotificationRelay}).
 */
@Configuration
@EnableAsync
@ConditionalOnProperty(name = "companion.messaging.enabled", havingValue = "true")
public class RabbitMessagingConfig {

    public static final String EXCHANGE = "companion.events";
    public static final String NOTIFICATIONS_QUEUE = "companion.notifications";
    public static final String DEAD_LETTER_EXCHANGE = "companion.events.dlx";
    public static final String DEAD_LETTER_QUEUE = "companion.notifications.dlq";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue notificationsQueue() {
        return QueueBuilder.durable(NOTIFICATIONS_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                .build();
    }

    /** Todos os eventos de post, resposta e usuário viram notificação. */
    @Bean
    Binding notificationsBinding(Queue notificationsQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(notificationsQueue).to(eventsExchange).with("#");
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DEAD_LETTER_QUEUE);
    }

    /** Mensagens em JSON (legíveis no painel do RabbitMQ). Usado ao publicar e ao consumir. */
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("com.companion.messaging");
    }
}
