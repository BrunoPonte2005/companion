package com.companion;

import com.companion.entities.AuditLog;
import com.companion.entities.Post;
import com.companion.entities.User;
import com.companion.enums.UserRole;
import com.companion.repositories.AuditLogRepository;
import com.companion.repositories.PostRepository;
import com.companion.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O AuditAspect registra as ações marcadas com @Audited, com sucesso ou falha. */
@SpringBootTest
@AutoConfigureMockMvc
class AuditIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired AuditLogRepository auditLogRepository;
    @Autowired com.companion.services.PostService postService;

    @Test
    void recordsSuccessfulAndFailedAdminActions() throws Exception {
        User admin = profileUser("au-admin@edu.unifor.br", "auadmin", UserRole.ADMIN);
        User student = profileUser("au-aluno@edu.unifor.br", "aualuno", UserRole.USER);

        mockMvc.perform(patch("/api/admin/users/{id}/status", student.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isOk());

        AuditLog suspended = logsOf(admin, "ALTERAR_STATUS_USUARIO").getFirst();
        assertTrue(suspended.isSuccess());
        assertEquals("USUARIO", suspended.getTargetType());
        assertEquals(student.getId(), suspended.getTargetId());
        assertEquals("aualuno", suspended.getTargetUsername());
        assertTrue(suspended.getDetails().contains("SUSPENDED"), suspended.getDetails());

        // Falha também fica registrada, com o motivo.
        mockMvc.perform(delete("/api/admin/users/{id}", 999999L).with(as(admin)))
                .andExpect(status().isNotFound());
        AuditLog failed = logsOf(admin, "EXCLUIR_USUARIO").getFirst();
        assertFalse(failed.isSuccess());
        assertEquals(999999L, failed.getTargetId());
        assertTrue(failed.getError().startsWith("ResourceNotFoundException"), failed.getError());

        // A aba Auditoria lista os registros, mais recentes primeiro, só para administração.
        mockMvc.perform(get("/api/admin/audit-logs").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].action").value("EXCLUIR_USUARIO"))
                .andExpect(jsonPath("$.content[0].success").value(false))
                .andExpect(jsonPath("$.content[0].actor.username").value("auadmin"));
        mockMvc.perform(get("/api/admin/audit-logs").with(as(student)))
                .andExpect(status().isForbidden());
    }

    @Test
    void keepsTheUsernameOfADeletedUser() throws Exception {
        User admin = profileUser("au-admin2@edu.unifor.br", "auadmin2", UserRole.ADMIN);
        User student = profileUser("au-excluido@edu.unifor.br", "auexcluido", UserRole.USER);

        mockMvc.perform(delete("/api/admin/users/{id}", student.getId()).with(as(admin)))
                .andExpect(status().isNoContent());

        // A conta foi anonimizada, mas a auditoria guarda o @ de antes.
        AuditLog deleted = logsOf(admin, "EXCLUIR_USUARIO").getFirst();
        assertTrue(deleted.isSuccess());
        assertEquals("auexcluido", deleted.getTargetUsername());
        mockMvc.perform(get("/api/admin/audit-logs").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].targetUsername").value("auexcluido"));
    }

    @Test
    void recordsContentDeletionByItsAuthor() throws Exception {
        User author = profileUser("au-autor@edu.unifor.br", "auautor", UserRole.USER);
        Post question = postRepository.saveAndFlush(new Post(author, Set.of(), "Duvida", "Conteudo"));

        mockMvc.perform(delete("/api/posts/{id}", question.getId()).with(as(author)))
                .andExpect(status().isNoContent());

        AuditLog deleted = logsOf(author, "EXCLUIR_DUVIDA").getFirst();
        assertTrue(deleted.isSuccess());
        assertEquals("DUVIDA", deleted.getTargetType());
        assertEquals(question.getId(), deleted.getTargetId());
    }

    @Test
    void timingAspectWrapsTheRealServices() {
        var advisors = ((org.springframework.aop.framework.Advised) postService).getAdvisors();
        assertTrue(java.util.Arrays.stream(advisors)
                .anyMatch(advisor -> advisor.toString().contains("ServiceTimingAspect")));
    }

    private List<AuditLog> logsOf(User actor, String action) {
        return auditLogRepository.findAll().stream()
                .filter(log -> log.getActor() != null && log.getActor().getId().equals(actor.getId()))
                .filter(log -> log.getAction().equals(action))
                .toList();
    }

    private User profileUser(String email, String username, UserRole role) {
        User user = new User(email);
        user.updateProfile("Pessoa " + username, username, null, null, null, null);
        user.changeRole(role);
        return userRepository.saveAndFlush(user);
    }

    private RequestPostProcessor as(User user) {
        return jwt().jwt(token -> token.subject(String.valueOf(user.getId())))
                .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }
}
