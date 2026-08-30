package com.pedidosagua.backend.conversation;

public record IncomingLocation(
        Double latitude,
        Double longitude,
        String address,
        String name
) {
}
