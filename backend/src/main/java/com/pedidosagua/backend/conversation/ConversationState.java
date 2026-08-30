package com.pedidosagua.backend.conversation;

public enum ConversationState {
    WAITING_FOR_NAME,
    WAITING_FOR_FLAVOR,
    WAITING_FOR_QUANTITY,
    WAITING_ADD_ANOTHER,
    WAITING_FOR_LOCATION,
    WAITING_CONFIRMATION,
    COMPLETED,
    CANCELLED
}
