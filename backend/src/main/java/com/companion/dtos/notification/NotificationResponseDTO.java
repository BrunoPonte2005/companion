package com.companion.dtos.notification;

import com.companion.dtos.user.UserSummaryResponseDTO;
import com.companion.enums.NotificationType;

import java.time.LocalDateTime;

/**
 * Uma notificação para a tela. O texto ("respondeu sua dúvida") fica no
 * frontend, a partir do type.
 *
 * @param postId    dúvida para abrir ao clicar (null em USER_FOLLOWED)
 * @param postTitle título dessa dúvida
 */
public record NotificationResponseDTO(
        Long id,
        NotificationType type,
        UserSummaryResponseDTO actor,
        Long postId,
        String postTitle,
        Long replyId,
        LocalDateTime createdAt,
        boolean read
) {
}
