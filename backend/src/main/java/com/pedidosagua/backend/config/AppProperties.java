package com.pedidosagua.backend.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String jwtSecret,
        @NotNull Duration jwtExpiration,
        @NotBlank String adminName,
        @NotBlank String adminEmail,
        @NotBlank String adminPassword,
        @NotNull Duration conversationSessionTtl,
        boolean mockNotifications,
        String fcmServiceAccountFile,
        String fcmProjectId,
        String fcmClientEmail,
        String fcmPrivateKey,
        boolean routingEnabled,
        @NotBlank String routingBaseUrl,
        @NotBlank String routingProfile,
        @NotBlank String routingUserAgent
) {
}
