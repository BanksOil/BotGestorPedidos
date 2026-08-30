package com.pedidosagua.backend.conversation;

public record TemporaryOrderItem(
        Long flavorId,
        String flavorName,
        Integer quantity
) {
}

