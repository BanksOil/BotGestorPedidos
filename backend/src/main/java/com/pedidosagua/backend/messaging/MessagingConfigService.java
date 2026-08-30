package com.pedidosagua.backend.messaging;

import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.messaging.MessagingConfigDtos.MessagingConfigResponse;
import com.pedidosagua.backend.messaging.MessagingConfigDtos.UpdateMessagingConfigRequest;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MessagingConfigService {

    private final MessagingConfigRepository messagingConfigRepository;

    public List<MessagingConfigResponse> findAll() {
        ensureDefaults();
        return messagingConfigRepository.findAll().stream()
                .sorted((left, right) -> left.getChannel().name().compareTo(right.getChannel().name()))
                .map(this::toResponse)
                .toList();
    }

    public MessagingConfigResponse findByChannel(MessagingChannel channel) {
        ensureDefaults();
        return toResponse(getEntity(channel));
    }

    public MessagingConfig getEntity(MessagingChannel channel) {
        ensureDefaults();
        return messagingConfigRepository.findByChannel(channel)
                .orElseThrow(() -> new IllegalArgumentException("Configuracion de mensajeria no encontrada"));
    }

    public MessagingConfig getEnabledConfig(MessagingChannel channel) {
        MessagingConfig config = getEntity(channel);
        if (!config.isEnabled()) {
            throw new IllegalArgumentException("El canal " + channel.name() + " no esta habilitado");
        }
        return config;
    }

    @Transactional
    public void updateTelegramWebhookSecret(String secret) {
        MessagingConfig config = getEntity(MessagingChannel.TELEGRAM);
        config.setTelegramWebhookSecret(normalize(secret));
        messagingConfigRepository.save(config);
    }

    @Transactional
    public MessagingConfigResponse update(MessagingChannel channel, UpdateMessagingConfigRequest request) {
        MessagingConfig config = messagingConfigRepository.findByChannel(channel)
                .orElseGet(() -> MessagingConfig.builder()
                        .channel(channel)
                        .enabled(false)
                        .build());

        config.setEnabled(request.enabled());
        config.setWhatsappVerifyToken(normalize(request.whatsappVerifyToken()));
        config.setWhatsappApiVersion(normalize(request.whatsappApiVersion()));
        config.setWhatsappAccessToken(normalize(request.whatsappAccessToken()));
        config.setWhatsappPhoneNumberId(normalize(request.whatsappPhoneNumberId()));
        config.setWhatsappBusinessAccountId(normalize(request.whatsappBusinessAccountId()));
        config.setTelegramBotToken(normalize(request.telegramBotToken()));
        config.setTelegramWebhookSecret(normalize(request.telegramWebhookSecret()));

        validateForChannel(config);
        return toResponse(messagingConfigRepository.save(config));
    }

    @Transactional
    public void ensureDefaults() {
        Arrays.stream(MessagingChannel.values()).forEach(channel -> {
            if (messagingConfigRepository.findByChannel(channel).isEmpty()) {
                messagingConfigRepository.save(defaultConfig(channel));
            }
        });
    }

    private MessagingConfig defaultConfig(MessagingChannel channel) {
        return MessagingConfig.builder()
                .channel(channel)
                .enabled(false)
                .whatsappApiVersion(channel == MessagingChannel.WHATSAPP ? "v20.0" : null)
                .build();
    }

    private void validateForChannel(MessagingConfig config) {
        if (!config.isEnabled()) {
            return;
        }

        if (config.getChannel() == MessagingChannel.WHATSAPP) {
            require(config.getWhatsappVerifyToken(), "El verify token de WhatsApp es obligatorio");
            require(config.getWhatsappApiVersion(), "La version de API de WhatsApp es obligatoria");
            require(config.getWhatsappAccessToken(), "El access token de WhatsApp es obligatorio");
            require(config.getWhatsappPhoneNumberId(), "El phone number id de WhatsApp es obligatorio");
        }

        if (config.getChannel() == MessagingChannel.TELEGRAM) {
            require(config.getTelegramBotToken(), "El bot token de Telegram es obligatorio");
        }
    }

    private void require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private MessagingConfigResponse toResponse(MessagingConfig config) {
        return new MessagingConfigResponse(
                config.getId(),
                config.getChannel(),
                config.isEnabled(),
                mask(config.getWhatsappVerifyToken()),
                config.getWhatsappApiVersion(),
                hasValue(config.getWhatsappAccessToken()),
                config.getWhatsappPhoneNumberId(),
                config.getWhatsappBusinessAccountId(),
                hasValue(config.getTelegramBotToken()),
                hasValue(config.getTelegramWebhookSecret()),
                config.getUpdatedAt()
        );
    }

    private boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }

    private String mask(String value) {
        if (!hasValue(value)) {
            return null;
        }
        if (value.length() <= 4) {
            return "*".repeat(value.length());
        }
        return "*".repeat(value.length() - 4) + value.substring(value.length() - 4);
    }
}
