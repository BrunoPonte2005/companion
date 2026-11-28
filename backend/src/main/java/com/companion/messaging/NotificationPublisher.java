package com.companion.messaging;

import com.companion.entities.Post;
import com.companion.entities.PostComment;
import com.companion.entities.User;
import com.companion.enums.NotificationType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Ponto único onde os services anunciam o que aconteceu. Eles não sabem quem
 * vai tratar o evento nem se existe RabbitMQ: só publicam, e o relay
 * ({@link RabbitNotificationRelay} ou {@link LocalNotificationRelay}) leva o
 * evento adiante depois do commit.
 */
@Component
public class NotificationPublisher {

    private final ApplicationEventPublisher publisher;

    public NotificationPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void postAnswered(PostComment reply, User actor) {
        Post post = reply.getPost();
        publish(NotificationType.POST_ANSWERED, post.getAuthor(), actor, post.getId(), reply.getId());
    }

    public void replyCommented(PostComment reply, User actor) {
        publish(NotificationType.REPLY_COMMENTED, reply.getAuthor(), actor, reply.getPost().getId(), reply.getId());
    }

    public void postLiked(Post post, User actor) {
        publish(NotificationType.POST_LIKED, post.getAuthor(), actor, post.getId(), null);
    }

    public void userFollowed(User followed, User actor) {
        publish(NotificationType.USER_FOLLOWED, followed, actor, null, null);
    }

    private void publish(NotificationType type, User recipient, User actor, Long postId, Long replyId) {
        // Ninguém é avisado sobre o que fez no próprio conteúdo.
        if (recipient.getId().equals(actor.getId())) return;
        publisher.publishEvent(NotificationEvent.of(type, recipient.getId(), actor.getId(), postId, replyId));
    }
}
