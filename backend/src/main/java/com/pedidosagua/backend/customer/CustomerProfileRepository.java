package com.pedidosagua.backend.customer;

import com.pedidosagua.backend.conversation.MessagingChannel;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
    Optional<CustomerProfile> findByChannelAndChannelUserId(MessagingChannel channel, String channelUserId);
}
