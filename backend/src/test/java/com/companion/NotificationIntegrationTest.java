package com.companion;

import com.companion.entities.Post;
import com.companion.entities.PostComment;
import com.companion.entities.User;
import com.companion.enums.NotificationType;
import com.companion.enums.UserRole;
import com.companion.messaging.NotificationEvent;
import com.companion.repositories.NotificationRepository;
import com.companion.repositories.PostCommentRepository;
import com.companion.repositories.PostRepository;
import com.companion.repositories.UserRepository;
import com.companion.services.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Nos testes a mensageria fica desligada: o LocalNotificationRelay cria a
 * notificação logo após o commit, pelo mesmo NotificationService que o
 * consumidor do RabbitMQ usa.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NotificationIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired PostCommentRepository replyRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired NotificationService notificationService;

    @Test
    void replyCommentLikeAndFollowNotifyTheOwnerOnce() throws Exception {
        User asker = profileUser("nt-autor@edu.unifor.br", "ntautor");
        User helper = profileUser("nt-ajuda@edu.unifor.br", "ntajuda");
        Post question = postRepository.saveAndFlush(new Post(asker, Set.of(), "Como usar recursao?", "Conteudo"));

        // Resposta na dúvida: avisa quem perguntou.
        String reply = mockMvc.perform(post("/api/posts/{id}/comments", question.getId()).with(as(helper))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Pense no caso base\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long replyId = ((Number) com.jayway.jsonpath.JsonPath.read(reply, "$.id")).longValue();

        // Comentário dentro da resposta: avisa quem respondeu.
        mockMvc.perform(post("/api/replies/{id}/comments", replyId).with(as(asker))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Valeu!\"}"))
                .andExpect(status().isCreated());

        // Curtir, descurtir e curtir de novo: um aviso só.
        mockMvc.perform(post("/api/posts/{id}/likes", question.getId()).with(as(helper))).andExpect(status().isOk());
        mockMvc.perform(delete("/api/posts/{id}/likes", question.getId()).with(as(helper)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/posts/{id}/likes", question.getId()).with(as(helper))).andExpect(status().isOk());

        mockMvc.perform(post("/api/users/{id}/follow", asker.getId()).with(as(helper))).andExpect(status().isOk());

        // A própria pessoa curtindo a própria dúvida não gera aviso.
        mockMvc.perform(post("/api/posts/{id}/likes", question.getId()).with(as(asker))).andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications/unread-count").with(as(asker)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(3));
        mockMvc.perform(get("/api/notifications").with(as(asker)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                // Mais recente primeiro.
                .andExpect(jsonPath("$.content[0].type").value("USER_FOLLOWED"))
                .andExpect(jsonPath("$.content[0].postId").doesNotExist())
                .andExpect(jsonPath("$.content[1].type").value("POST_LIKED"))
                .andExpect(jsonPath("$.content[2].type").value("POST_ANSWERED"))
                .andExpect(jsonPath("$.content[2].actor.username").value("ntajuda"))
                .andExpect(jsonPath("$.content[2].postTitle").value("Como usar recursao?"))
                .andExpect(jsonPath("$.content[2].replyId").value(replyId))
                .andExpect(jsonPath("$.content[2].read").value(false));

        mockMvc.perform(get("/api/notifications").with(as(helper)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("REPLY_COMMENTED"))
                .andExpect(jsonPath("$.content[0].actor.username").value("ntautor"));

        // Marcar como lida: uma, depois todas. Ninguém marca a notificação de outra pessoa.
        long firstId = notificationRepository.findAll().stream()
                .filter(n -> n.getRecipient().getId().equals(asker.getId()))
                .filter(n -> n.getType() == NotificationType.POST_ANSWERED)
                .findFirst().orElseThrow().getId();
        mockMvc.perform(patch("/api/notifications/{id}/read", firstId).with(as(helper)))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/notifications/{id}/read", firstId).with(as(asker)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/notifications/unread-count").with(as(asker))).andExpect(jsonPath("$.count").value(2));
        mockMvc.perform(patch("/api/notifications/read-all").with(as(asker))).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/notifications/unread-count").with(as(asker))).andExpect(jsonPath("$.count").value(0));
        mockMvc.perform(get("/api/notifications/unread-count").with(as(helper))).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void hidesNotificationsAboutDeletedPostsAndRequiresLogin() throws Exception {
        User asker = profileUser("nt-apagada@edu.unifor.br", "ntapagada");
        User helper = profileUser("nt-curte@edu.unifor.br", "ntcurte");
        Post question = postRepository.saveAndFlush(new Post(asker, Set.of(), "Duvida", "Conteudo"));

        mockMvc.perform(post("/api/posts/{id}/likes", question.getId()).with(as(helper))).andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications/unread-count").with(as(asker))).andExpect(jsonPath("$.count").value(1));

        question.delete();
        postRepository.saveAndFlush(question);
        mockMvc.perform(get("/api/notifications").with(as(asker))).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/notifications/unread-count").with(as(asker))).andExpect(jsonPath("$.count").value(0));

        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void sameEventDeliveredTwiceCreatesOneNotification() {
        User asker = profileUser("nt-repetido@edu.unifor.br", "ntrepetido");
        User helper = profileUser("nt-repete@edu.unifor.br", "ntrepete");
        Post question = postRepository.saveAndFlush(new Post(asker, Set.of(), "Duvida", "Conteudo"));
        PostComment reply = replyRepository.saveAndFlush(new PostComment(question, helper, "Resposta"));

        NotificationEvent event = NotificationEvent.of(NotificationType.POST_ANSWERED,
                asker.getId(), helper.getId(), question.getId(), reply.getId());
        // Simula o RabbitMQ entregando a mesma mensagem duas vezes.
        notificationService.handle(event);
        notificationService.handle(event);

        assertEquals(1, notificationRepository.findAll().stream()
                .filter(n -> n.getEventId().equals(event.eventId().toString())).count());
    }

    private User profileUser(String email, String username) {
        User user = new User(email);
        user.updateProfile("Pessoa " + username, username, null, null, null, null);
        user.changeRole(UserRole.USER);
        return userRepository.saveAndFlush(user);
    }

    private RequestPostProcessor as(User user) {
        return jwt().jwt(token -> token.subject(String.valueOf(user.getId())))
                .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }
}
