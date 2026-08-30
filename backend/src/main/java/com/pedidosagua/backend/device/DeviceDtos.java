package com.pedidosagua.backend.device;

import jakarta.validation.constraints.NotBlank;

public class DeviceDtos {
    public record RegisterDeviceRequest(@NotBlank String token, @NotBlank String platform) {
    }

    public record UnregisterDeviceRequest(@NotBlank String token) {
    }
}

