package com.pedidosagua.backend.telegram;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "processed_telegram_updates")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedTelegramUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "telegram_update_id", nullable = false, unique = true)
    private Long telegramUpdateId;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @PrePersist
    public void prePersist() {
        receivedAt = Instant.now();
    }
}
