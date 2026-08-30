package com.pedidosagua.backend.telegram;

import com.pedidosagua.backend.telegram.TelegramAdminDtos.GenerateTelegramWebhookSecretResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.RegisterTelegramWebhookRequest;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.RegisterTelegramWebhookResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.TelegramBotInfoResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.TelegramWebhookInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/telegram")
@RequiredArgsConstructor
public class TelegramAdminController {

    private final TelegramService telegramService;

    @GetMapping("/bot-info")
    public TelegramBotInfoResponse getBotInfo() {
        return telegramService.getBotInfo();
    }

    @GetMapping("/webhook-info")
    public TelegramWebhookInfoResponse getWebhookInfo() {
        return telegramService.getWebhookInfo();
    }

    @PostMapping("/generate-webhook-secret")
    public GenerateTelegramWebhookSecretResponse generateWebhookSecret() {
        return telegramService.generateWebhookSecret();
    }

    @PostMapping("/register-webhook")
    public RegisterTelegramWebhookResponse registerWebhook(@RequestBody RegisterTelegramWebhookRequest request) {
        return telegramService.registerWebhook(request);
    }
}
