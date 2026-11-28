package com.companion.repositories;

import com.companion.entities.Notification;
import com.companion.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * Notificações que ainda fazem sentido mostrar: quem agiu continua ativo e a
     * dúvida ou resposta envolvida não foi excluída.
     */
    String VISIBLE = """
            n.recipient.id = :recipientId
            and n.actor.status = com.companion.enums.UserStatus.ACTIVE
            and (p is null or p.deletedAt is null)
            and (r is null or r.deletedAt is null)
            """;

    @EntityGraph(attributePaths = {"actor", "post", "reply"})
    @Query(value = "select n from Notification n left join n.post p left join n.reply r where " + VISIBLE,
            countQuery = "select count(n) from Notification n left join n.post p left join n.reply r where " + VISIBLE)
    Page<Notification> findVisible(@Param("recipientId") Long recipientId, Pageable pageable);

    @Query("select count(n) from Notification n left join n.post p left join n.reply r where "
            + VISIBLE + " and n.readAt is null")
    long countUnread(@Param("recipientId") Long recipientId);

    boolean existsByEventId(String eventId);

    /** Para não repetir o aviso quando alguém descurte e curte de novo (ou deixa de seguir e segue). */
    boolean existsByRecipientIdAndActorIdAndTypeAndPostIdAndReadAtIsNull(
            Long recipientId, Long actorId, NotificationType type, Long postId);

    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.recipient.id = :recipientId and n.readAt is null")
    int markAllRead(@Param("recipientId") Long recipientId, @Param("now") LocalDateTime now);
}
