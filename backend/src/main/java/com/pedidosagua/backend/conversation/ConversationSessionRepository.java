package com.pedidosagua.backend.conversation;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationSessionRepository extends JpaRepository<ConversationSession, Long> {
    Optional<ConversationSession> findByChannelAndChannelUserId(MessagingChannel channel, String channelUserId);
    void deleteByChannelAndChannelUserId(MessagingChannel channel, String channelUserId);
}
