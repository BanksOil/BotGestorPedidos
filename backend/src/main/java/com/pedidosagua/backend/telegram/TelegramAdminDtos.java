package com.pedidosagua.backend.telegram;

public class TelegramAdminDtos {

    public record GenerateTelegramWebhookSecretResponse(
            boolean ok,
            String telegramWebhookSecret,
            boolean secretConfigured
    ) {
    }

    public record TelegramBotInfoResponse(
            boolean ok,
            Long id,
            String username,
            String firstName,
            boolean canJoinGroups,
            boolean canReadAllGroupMessages,
            boolean supportsInlineQueries
    ) {
    }

    public record TelegramWebhookInfoResponse(
            boolean ok,
            String url,
            boolean hasCustomCertificate,
            long pendingUpdateCount,
            String lastErrorDate,
            String lastErrorMessage,
            Integer maxConnections,
            String ipAddress
    ) {
    }

    public record RegisterTelegramWebhookRequest(String publicBaseUrl) {
    }

    public record RegisterTelegramWebhookResponse(
            boolean ok,
            String description,
            String webhookUrl,
            boolean secretConfigured
    ) {
    }
}
