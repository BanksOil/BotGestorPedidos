package com.pedidosagua.backend.conversation;

public record ConversationMessage(
        MessagingChannel channel,
        String channelUserId,
        String channelContact,
        String text,
        IncomingLocation location,
        Integer platformMessageId
) {
}
