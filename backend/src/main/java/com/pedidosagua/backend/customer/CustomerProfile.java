package com.pedidosagua.backend.customer;

import com.pedidosagua.backend.conversation.MessagingChannel;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(
        name = "customer_profiles",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_customer_profiles_channel_user",
                columnNames = {"channel", "channel_user_id"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private MessagingChannel channel;

    @Column(name = "channel_user_id", nullable = false, length = 120)
    private String channelUserId;

    @Column(name = "channel_contact", length = 120)
    private String channelContact;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "preferential_pricing", nullable = false)
    @Builder.Default
    private boolean preferentialPricing = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (channel == null) {
            channel = MessagingChannel.WHATSAPP;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }
}
