package com.companion.services;

import com.companion.dtos.common.PageResponse;
import com.companion.dtos.notification.NotificationResponseDTO;
import com.companion.dtos.notification.UnreadCountDTO;
import com.companion.entities.Notification;
import com.companion.entities.Post;
import com.companion.entities.PostComment;
import com.companion.entities.User;
import com.companion.enums.NotificationType;
import com.companion.enums.UserStatus;
import com.companion.exceptions.ResourceNotFoundException;
import com.companion.messaging.NotificationEvent;
import com.companion.repositories.NotificationRepository;
import com.companion.repositories.PostCommentRepository;
import com.companion.repositories.PostRepository;
import com.companion.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Cria as notificações a partir dos eventos (vindos do RabbitMQ ou, sem ele,
 * direto do backend) e atende a tela de notificações.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostCommentRepository replyRepository;
    private final UserService userService;
    private final AuthenticatedUserService authenticatedUserService;

    public NotificationService(NotificationRepository repository, UserRepository userRepository,
                               PostRepository postRepository, PostCommentRepository replyRepository,
                               UserService userService, AuthenticatedUserService authenticatedUserService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.replyRepository = replyRepository;
        this.userService = userService;
        this.authenticatedUserService = authenticatedUserService;
    }

    /**
     * Transforma um evento em notificação. Ignora (sem erro) o que não faz mais
     * sentido avisar: evento repetido, a pessoa agindo sobre o próprio conteúdo,
     * conta inativa, dúvida ou resposta já excluída, ou um aviso igual ainda não lido.
     *
     * Transação própria: roda depois do commit de quem publicou o evento.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(NotificationEvent event) {
        String eventId = event.eventId().toString();
        if (repository.existsByEventId(eventId)) {
            log.debug("Evento {} já processado", eventId);
            return;
        }
        if (event.recipientId() == null || event.recipientId().equals(event.actorId())) return;

        User recipient = userRepository.findById(event.recipientId()).orElse(null);
        User actor = userRepository.findById(event.actorId()).orElse(null);
        if (!isActive(recipient) || !isActive(actor)) return;

        Post post = event.postId() == null ? null : postRepository.findById(event.postId()).orElse(null);
        PostComment reply = event.replyId() == null ? null : replyRepository.findById(event.replyId()).orElse(null);
        if (event.postId() != null && (post == null || post.isDeleted())) return;
        if (event.replyId() != null && (reply == null || reply.isDeleted())) return;

        if (isRepeatable(event.type()) && repository.existsByRecipientIdAndActorIdAndTypeAndPostIdAndReadAtIsNull(
                recipient.getId(), actor.getId(), event.type(), event.postId())) {
            return;
        }
        repository.save(new Notification(eventId, event.type(), recipient, actor, post, reply));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponseDTO> list(int page, int size) {
        Long userId = authenticatedUserService.getCurrentUser().getId();
        var pageable = PageRequest.of(page, Math.min(size, 50),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.from(repository.findVisible(userId, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public UnreadCountDTO unreadCount() {
        return new UnreadCountDTO(repository.countUnread(authenticatedUserService.getCurrentUser().getId()));
    }

    @Transactional
    public void markRead(Long id) {
        Long userId = authenticatedUserService.getCurrentUser().getId();
        Notification notification = repository.findByIdAndRecipientId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada"));
        notification.markRead();
    }

    @Transactional
    public void markAllRead() {
        repository.markAllRead(authenticatedUserService.getCurrentUser().getId(), LocalDateTime.now());
    }

    private NotificationResponseDTO toResponse(Notification notification) {
        Post post = notification.getPost();
        PostComment reply = notification.getReply();
        return new NotificationResponseDTO(notification.getId(), notification.getType(),
                userService.toSummary(notification.getActor()),
                post == null ? null : post.getId(), post == null ? null : post.getTitle(),
                reply == null ? null : reply.getId(),
                notification.getCreatedAt(), notification.isRead());
    }

    private static boolean isActive(User user) {
        return user != null && user.getStatus() == UserStatus.ACTIVE;
    }

    /** Curtir e seguir podem ser desfeitos e refeitos; responder e comentar sempre geram aviso novo. */
    private static boolean isRepeatable(NotificationType type) {
        return type == NotificationType.POST_LIKED || type == NotificationType.USER_FOLLOWED;
    }
}
