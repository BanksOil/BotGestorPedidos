package com.pedidosagua.backend.messaging;

import com.pedidosagua.backend.conversation.MessagingChannel;
import java.time.Instant;

public class MessagingConfigDtos {

    public record MessagingConfigResponse(
            Long id,
            MessagingChannel channel,
            boolean enabled,
            String whatsappVerifyTokenMasked,
            String whatsappApiVersion,
            boolean whatsappAccessTokenConfigured,
            String whatsappPhoneNumberId,
            String whatsappBusinessAccountId,
            boolean telegramBotTokenConfigured,
            boolean telegramWebhookSecretConfigured,
            Instant updatedAt
    ) {
    }

    public record UpdateMessagingConfigRequest(
            boolean enabled,
            String whatsappVerifyToken,
            String whatsappApiVersion,
            String whatsappAccessToken,
            String whatsappPhoneNumberId,
            String whatsappBusinessAccountId,
            String telegramBotToken,
            String telegramWebhookSecret
    ) {
    }
}
