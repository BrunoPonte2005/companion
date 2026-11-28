package com.companion.messaging;

import com.companion.entities.Post;
import com.companion.entities.User;
import com.companion.enums.UserRole;
import com.companion.repositories.NotificationRepository;
import com.companion.repositories.PostRepository;
import com.companion.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mensageria ligada, mas sem RabbitMQ no ar (porta fechada): o backend sobe,
 * a curtida funciona e a notificação é criada pelo caminho de reserva.
 */
@SpringBootTest(properties = {
        "companion.messaging.enabled=true",
        "spring.rabbitmq.addresses=amqp://guest:guest@127.0.0.1:1",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
@AutoConfigureMockMvc
class MessagingWithoutBrokerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired NotificationRepository notificationRepository;

    @Test
    void likeStillNotifiesWhenTheBrokerIsDown() throws Exception {
        User asker = profileUser("mb-autor@edu.unifor.br", "mbautor");
        User fan = profileUser("mb-fa@edu.unifor.br", "mbfa");
        Post question = postRepository.saveAndFlush(new Post(asker, Set.of(), "Duvida", "Conteudo"));

        mockMvc.perform(post("/api/posts/{id}/likes", question.getId())
                        .with(jwt().jwt(token -> token.subject(String.valueOf(fan.getId())))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());

        // A publicação roda em outra thread: espera até 10 s pela notificação.
        long deadline = System.currentTimeMillis() + 10_000;
        boolean created = false;
        while (!created && System.currentTimeMillis() < deadline) {
            created = notificationRepository.countUnread(asker.getId()) == 1;
            if (!created) Thread.sleep(100);
        }
        assertTrue(created, "a notificação deveria ser criada mesmo sem RabbitMQ");
    }

    private User profileUser(String email, String username) {
        User user = new User(email);
        user.updateProfile("Pessoa " + username, username, null, null, null, null);
        user.changeRole(UserRole.USER);
        return userRepository.saveAndFlush(user);
    }
}
