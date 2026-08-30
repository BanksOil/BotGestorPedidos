package com.pedidosagua.backend.conversation;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(
        name = "conversation_sessions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_conversation_sessions_channel_user",
                columnNames = {"channel", "channel_user_id"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private MessagingChannel channel;

    @Column(name = "channel_user_id", nullable = false, length = 120)
    private String channelUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_state", nullable = false, length = 40)
    private ConversationState currentState;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "selected_flavor_id")
    private Long selectedFlavorId;

    @Column(name = "temporary_items", columnDefinition = "LONGTEXT")
    private String temporaryItems;

    @Column(name = "delivery_address", length = 255)
    private String deliveryAddress;

    @Column(name = "delivery_latitude")
    private Double deliveryLatitude;

    @Column(name = "delivery_longitude")
    private Double deliveryLongitude;

    @Column(name = "delivery_location_source", length = 40)
    private String deliveryLocationSource;

    @Column(name = "last_interaction_at", nullable = false)
    private Instant lastInteractionAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        if (channel == null) {
            channel = MessagingChannel.WHATSAPP;
        }
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }
}
