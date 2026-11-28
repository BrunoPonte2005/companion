package com.companion.messaging;

import com.companion.entities.Post;
import com.companion.entities.User;
import com.companion.enums.UserRole;
import com.companion.repositories.NotificationRepository;
import com.companion.repositories.PostRepository;
import com.companion.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Passa por um RabbitMQ de verdade: curtida → exchange → fila → consumidor →
 * notificação. Só roda com a variável RABBITMQ_TEST_URL, por exemplo:
 *
 *   docker run -d --name companion-rabbit-teste -p 5672:5672 rabbitmq:4-management
 *   $env:RABBITMQ_TEST_URL="amqp://guest:guest@localhost:5672"; .\gradlew.bat test
 */
@EnabledIfEnvironmentVariable(named = "RABBITMQ_TEST_URL", matches = "amqp.*")
@SpringBootTest(properties = {
        "companion.messaging.enabled=true",
        "spring.rabbitmq.addresses=${RABBITMQ_TEST_URL}"
})
@AutoConfigureMockMvc
class RabbitMqEndToEndIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired AmqpAdmin amqpAdmin;

    @Test
    void likeTravelsThroughTheQueueAndBecomesANotification() throws Exception {
        User asker = profileUser("e2e-autor@edu.unifor.br", "e2eautor");
        User fan = profileUser("e2e-fa@edu.unifor.br", "e2efa");
        Post question = postRepository.saveAndFlush(new Post(asker, Set.of(), "Duvida", "Conteudo"));

        mockMvc.perform(post("/api/posts/{id}/likes", question.getId())
                        .with(jwt().jwt(token -> token.subject(String.valueOf(fan.getId())))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());

        long deadline = System.currentTimeMillis() + 15_000;
        boolean created = false;
        while (!created && System.currentTimeMillis() < deadline) {
            created = notificationRepository.countUnread(asker.getId()) == 1;
            if (!created) Thread.sleep(100);
        }
        assertTrue(created, "a notificação deveria chegar pelo RabbitMQ");

        // A estrutura foi criada no broker, com a dead-letter queue.
        assertNotNull(amqpAdmin.getQueueInfo(RabbitMessagingConfig.NOTIFICATIONS_QUEUE));
        assertNotNull(amqpAdmin.getQueueInfo(RabbitMessagingConfig.DEAD_LETTER_QUEUE));
    }

    private User profileUser(String email, String username) {
        User user = new User(email);
        user.updateProfile("Pessoa " + username, username, null, null, null, null);
        user.changeRole(UserRole.USER);
        return userRepository.saveAndFlush(user);
    }
}
