package com.pedidosagua.backend.messaging;

import com.pedidosagua.backend.conversation.MessagingChannel;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "messaging_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessagingConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private MessagingChannel channel;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "whatsapp_verify_token", length = 255)
    private String whatsappVerifyToken;

    @Column(name = "whatsapp_api_version", length = 30)
    private String whatsappApiVersion;

    @Column(name = "whatsapp_access_token", length = 500)
    private String whatsappAccessToken;

    @Column(name = "whatsapp_phone_number_id", length = 120)
    private String whatsappPhoneNumberId;

    @Column(name = "whatsapp_business_account_id", length = 120)
    private String whatsappBusinessAccountId;

    @Column(name = "telegram_bot_token", length = 255)
    private String telegramBotToken;

    @Column(name = "telegram_webhook_secret", length = 255)
    private String telegramWebhookSecret;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }
}
