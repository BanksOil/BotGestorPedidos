package com.pedidosagua.backend.messaging;

import com.pedidosagua.backend.conversation.MessagingChannel;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessagingConfigRepository extends JpaRepository<MessagingConfig, Long> {
    Optional<MessagingConfig> findByChannel(MessagingChannel channel);
}
