package com.pedidosagua.backend.auth;

import com.pedidosagua.backend.user.UserRole;

public record LoginResponse(
        String token,
        UserResponse user
) {
    public record UserResponse(Long id, String name, String email, UserRole role) {
    }
}
