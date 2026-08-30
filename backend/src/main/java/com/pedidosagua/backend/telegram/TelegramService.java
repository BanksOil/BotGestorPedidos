package com.pedidosagua.backend.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedidosagua.backend.conversation.ConversationMessage;
import com.pedidosagua.backend.conversation.ConversationReply;
import com.pedidosagua.backend.conversation.ConversationService;
import com.pedidosagua.backend.conversation.IncomingLocation;
import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.conversation.TelegramInlineKeyboard;
import com.pedidosagua.backend.conversation.TelegramInlineKeyboardButton;
import com.pedidosagua.backend.conversation.TelegramReplyKeyboard;
import com.pedidosagua.backend.conversation.TelegramReplyKeyboardButton;
import com.pedidosagua.backend.messaging.MessagingConfig;
import com.pedidosagua.backend.messaging.MessagingConfigService;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.GenerateTelegramWebhookSecretResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.RegisterTelegramWebhookRequest;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.RegisterTelegramWebhookResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.TelegramBotInfoResponse;
import com.pedidosagua.backend.telegram.TelegramAdminDtos.TelegramWebhookInfoResponse;
import java.security.SecureRandom;
import java.util.Base64;
import lombok.SneakyThrows;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@Slf4j
@RequiredArgsConstructor
public class TelegramService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final MessagingConfigService messagingConfigService;
    private final ProcessedTelegramUpdateRepository processedRepository;
    private final ConversationService conversationService;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GenerateTelegramWebhookSecretResponse generateWebhookSecret() {
        String secret = generateSecureSecret();
        messagingConfigService.updateTelegramWebhookSecret(secret);
        return new GenerateTelegramWebhookSecretResponse(true, secret, true);
    }

    public TelegramBotInfoResponse getBotInfo() {
        MessagingConfig config = getConfiguredConfig();
        JsonNode response = restTemplate.getForObject(buildTelegramUrl(config, "getMe"), JsonNode.class);
        JsonNode result = requireOk(response).path("result");
        return new TelegramBotInfoResponse(
                true,
                result.path("id").asLong(),
                result.path("username").asText(null),
                result.path("first_name").asText(null),
                result.path("can_join_groups").asBoolean(false),
                result.path("can_read_all_group_messages").asBoolean(false),
                result.path("supports_inline_queries").asBoolean(false)
        );
    }

    public TelegramWebhookInfoResponse getWebhookInfo() {
        MessagingConfig config = getConfiguredConfig();
        JsonNode response = restTemplate.getForObject(buildTelegramUrl(config, "getWebhookInfo"), JsonNode.class);
        JsonNode result = requireOk(response).path("result");
        return new TelegramWebhookInfoResponse(
                true,
                result.path("url").asText(null),
                result.path("has_custom_certificate").asBoolean(false),
                result.path("pending_update_count").asLong(0),
                result.path("last_error_date").isMissingNode() || result.path("last_error_date").isNull()
                        ? null
                        : result.path("last_error_date").asText(),
                result.path("last_error_message").asText(null),
                result.path("max_connections").isMissingNode() || result.path("max_connections").isNull()
                        ? null
                        : result.path("max_connections").asInt(),
                result.path("ip_address").asText(null)
        );
    }

    public RegisterTelegramWebhookResponse registerWebhook(RegisterTelegramWebhookRequest request) {
        MessagingConfig config = getConfiguredConfig();
        if (request == null || request.publicBaseUrl() == null || request.publicBaseUrl().isBlank()) {
            throw new IllegalArgumentException("La URL publica base es obligatoria");
        }

        String baseUrl = normalizePublicBaseUrl(request.publicBaseUrl());
        if (!baseUrl.startsWith("https://")) {
            throw new IllegalArgumentException("Telegram requiere una URL publica HTTPS para el webhook");
        }

        String webhookUrl = baseUrl + "/webhooks/telegram";
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(buildTelegramUrl(config, "setWebhook"))
                .queryParam("url", webhookUrl);
        if (config.getTelegramWebhookSecret() != null && !config.getTelegramWebhookSecret().isBlank()) {
            builder.queryParam("secret_token", config.getTelegramWebhookSecret());
        }

        JsonNode response = restTemplate.postForObject(builder.toUriString(), null, JsonNode.class);
        JsonNode root = requireOk(response);
        return new RegisterTelegramWebhookResponse(
                true,
                root.path("description").asText("Webhook registrado"),
                webhookUrl,
                config.getTelegramWebhookSecret() != null && !config.getTelegramWebhookSecret().isBlank()
        );
    }

    public void processWebhook(JsonNode payload, String secretToken) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (!config.isEnabled()) {
            log.info("Webhook de Telegram ignorado porque el canal esta deshabilitado");
            return;
        }

        validateSecretToken(config, secretToken);

        long updateId = payload.path("update_id").asLong(Long.MIN_VALUE);
        JsonNode callbackQuery = payload.path("callback_query");
        JsonNode message = callbackQuery.isMissingNode() ? payload.path("message") : callbackQuery.path("message");
        if (updateId == Long.MIN_VALUE || message.isMissingNode()) {
            return;
        }

        if (processedRepository.existsByTelegramUpdateId(updateId)) {
            return;
        }

        long chatId = message.path("chat").path("id").asLong(Long.MIN_VALUE);
        String chatType = message.path("chat").path("type").asText("");
        if (chatId == Long.MIN_VALUE || (!chatType.isBlank() && !"private".equals(chatType))) {
            return;
        }

        boolean callbackUpdate = !callbackQuery.isMissingNode();
        String text = callbackUpdate
                ? callbackQuery.path("data").asText("")
                : message.path("text").asText("");
        IncomingLocation location = callbackUpdate ? null : readLocation(message);
        Integer platformMessageId = message.path("message_id").isMissingNode()
                ? null
                : message.path("message_id").asInt();
        if (text.isBlank() && location == null) {
            return;
        }

        processedRepository.save(ProcessedTelegramUpdate.builder()
                .telegramUpdateId(updateId)
                .build());

        String chatIdText = Long.toString(chatId);
        ConversationReply reply = conversationService.processIncomingReply(new ConversationMessage(
                MessagingChannel.TELEGRAM,
                chatIdText,
                buildContact(callbackUpdate ? callbackQuery.path("from") : message.path("from"), chatIdText),
                text,
                location,
                platformMessageId
        ));

        if (reply.sendTelegramIntroSticker()) {
            sendIntroSticker(chatIdText);
        }

        deliverReply(chatIdText, reply, platformMessageId);

        if (callbackUpdate) {
            answerCallbackQuery(callbackQuery.path("id").asText(""));
        }
    }

    public void sendTextMessage(String chatId, String body) {
        sendTextMessage(chatId, body, null, null);
    }

    public void sendTextMessage(String chatId, String body, TelegramInlineKeyboard keyboard) {
        sendTextMessage(chatId, body, keyboard, null);
    }

    public void sendTextMessage(String chatId, String body, TelegramReplyKeyboard keyboard) {
        sendTextMessage(chatId, body, null, keyboard);
    }

    public void sendTextMessage(
            String chatId,
            String body,
            TelegramInlineKeyboard inlineKeyboard,
            TelegramReplyKeyboard replyKeyboard
    ) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (!config.isEnabled()) {
            log.info("Envio Telegram omitido porque el canal esta deshabilitado");
            return;
        }

        if (config.getTelegramBotToken() == null || config.getTelegramBotToken().isBlank()) {
            log.warn("No hay credenciales Telegram configuradas, se omite envio real");
            return;
        }

        String url = "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/sendMessage";
        JsonNode payload = buildTextPayload(chatId, null, body, inlineKeyboard, replyKeyboard);
        restTemplate.exchange(url, HttpMethod.POST, jsonEntity(payload), String.class);
    }

    @SneakyThrows
    public void sendIntroSticker(String chatId) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (!config.isEnabled()) {
            return;
        }

        if (config.getTelegramBotToken() == null || config.getTelegramBotToken().isBlank()) {
            return;
        }

        ClassPathResource sticker = new ClassPathResource("bot/frutamixbot-sticker.png");
        if (!sticker.exists()) {
            log.warn("No se encontro el sticker introductorio del bot para Telegram");
            return;
        }

        String url = "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/sendSticker";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> payload = new LinkedMultiValueMap<>();
        payload.add("chat_id", chatId);
        payload.add("sticker", sticker);

        restTemplate.postForEntity(url, new HttpEntity<>(payload, headers), String.class);
    }

    public void editTextMessage(String chatId, int messageId, String body, TelegramInlineKeyboard keyboard) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (!config.isEnabled()) {
            return;
        }

        if (config.getTelegramBotToken() == null || config.getTelegramBotToken().isBlank()) {
            return;
        }

        String url = "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/editMessageText";
        JsonNode payload = buildTextPayload(chatId, messageId, body, keyboard, null);
        restTemplate.exchange(url, HttpMethod.POST, jsonEntity(payload), String.class);
    }

    public void answerCallbackQuery(String callbackQueryId) {
        if (callbackQueryId == null || callbackQueryId.isBlank()) {
            return;
        }

        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (!config.isEnabled()) {
            return;
        }

        if (config.getTelegramBotToken() == null || config.getTelegramBotToken().isBlank()) {
            return;
        }

        String url = "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/answerCallbackQuery";
        JsonNode payload = objectMapper.createObjectNode()
                .put("callback_query_id", callbackQueryId);
        restTemplate.exchange(url, HttpMethod.POST, jsonEntity(payload), String.class);
    }

    private void validateSecretToken(MessagingConfig config, String secretToken) {
        if (config.getTelegramWebhookSecret() == null || config.getTelegramWebhookSecret().isBlank()) {
            return;
        }
        if (!config.getTelegramWebhookSecret().equals(secretToken)) {
            throw new IllegalArgumentException("Token de verificacion invalido");
        }
    }

    private IncomingLocation readLocation(JsonNode message) {
        JsonNode location = message.path("location");
        if (location.isMissingNode()) {
            return null;
        }

        double latitude = location.path("latitude").asDouble(Double.NaN);
        double longitude = location.path("longitude").asDouble(Double.NaN);
        if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
            return null;
        }

        return new IncomingLocation(latitude, longitude, null, null);
    }

    private void deliverReply(String chatId, ConversationReply reply, Integer platformMessageId) {
        if (reply.telegramInlineKeyboard() != null) {
            if (reply.replaceTelegramMessage() && platformMessageId != null) {
                editTextMessage(chatId, platformMessageId, reply.text(), reply.telegramInlineKeyboard());
                return;
            }

            sendTextMessage(chatId, reply.text(), reply.telegramInlineKeyboard());
            return;
        }

        if (reply.telegramReplyKeyboard() != null) {
            sendTextMessage(chatId, reply.text(), reply.telegramReplyKeyboard());
            return;
        }

        sendTextMessage(chatId, reply.text());
    }

    private JsonNode buildTextPayload(
            String chatId,
            Integer messageId,
            String body,
            TelegramInlineKeyboard inlineKeyboard,
            TelegramReplyKeyboard replyKeyboard
    ) {
        var payload = objectMapper.createObjectNode();
        payload.put("chat_id", chatId);
        if (messageId != null) {
            payload.put("message_id", messageId);
        }
        payload.put("text", body == null ? "" : body);

        if (inlineKeyboard != null && inlineKeyboard.rows() != null && !inlineKeyboard.rows().isEmpty()) {
            var markup = objectMapper.createObjectNode();
            var inlineKeyboardRows = objectMapper.createArrayNode();

            for (var rowButtons : inlineKeyboard.rows()) {
                var row = objectMapper.createArrayNode();
                for (TelegramInlineKeyboardButton button : rowButtons) {
                    var buttonNode = objectMapper.createObjectNode()
                            .put("text", button.text())
                            .put("callback_data", button.callbackData());
                    if (button.style() != null && !button.style().isBlank()) {
                        buttonNode.put("style", button.style());
                    }
                    row.add(buttonNode);
                }
                inlineKeyboardRows.add(row);
            }

            markup.set("inline_keyboard", inlineKeyboardRows);
            payload.set("reply_markup", markup);
        }

        if (replyKeyboard != null && replyKeyboard.rows() != null && !replyKeyboard.rows().isEmpty()) {
            var markup = objectMapper.createObjectNode();
            var keyboardRows = objectMapper.createArrayNode();

            for (var rowButtons : replyKeyboard.rows()) {
                var row = objectMapper.createArrayNode();
                for (TelegramReplyKeyboardButton button : rowButtons) {
                    var buttonNode = objectMapper.createObjectNode()
                            .put("text", button.text());
                    if (button.requestLocation()) {
                        buttonNode.put("request_location", true);
                    }
                    row.add(buttonNode);
                }
                keyboardRows.add(row);
            }

            markup.set("keyboard", keyboardRows);
            if (replyKeyboard.resizeKeyboard()) {
                markup.put("resize_keyboard", true);
            }
            if (replyKeyboard.oneTimeKeyboard()) {
                markup.put("one_time_keyboard", true);
            }
            if (replyKeyboard.persistent()) {
                markup.put("is_persistent", true);
            }
            if (replyKeyboard.inputFieldPlaceholder() != null && !replyKeyboard.inputFieldPlaceholder().isBlank()) {
                markup.put("input_field_placeholder", replyKeyboard.inputFieldPlaceholder());
            }
            payload.set("reply_markup", markup);
        }

        return payload;
    }

    private HttpEntity<String> jsonEntity(JsonNode payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(payload.toString(), headers);
    }

    private String buildContact(JsonNode from, String fallback) {
        String username = from.path("username").asText("");
        if (!username.isBlank()) {
            return "@" + username;
        }

        String firstName = from.path("first_name").asText("").trim();
        String lastName = from.path("last_name").asText("").trim();
        String fullName = (firstName + " " + lastName).trim();
        return fullName.isBlank() ? fallback : fullName;
    }

    private MessagingConfig getConfiguredConfig() {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.TELEGRAM);
        if (config.getTelegramBotToken() == null || config.getTelegramBotToken().isBlank()) {
            throw new IllegalArgumentException("El bot token de Telegram no esta configurado");
        }
        return config;
    }

    private String buildTelegramUrl(MessagingConfig config, String method) {
        return "https://api.telegram.org/bot" + config.getTelegramBotToken() + "/" + method;
    }

    private JsonNode requireOk(JsonNode response) {
        if (response == null || !response.path("ok").asBoolean(false)) {
            String description = response == null ? null : response.path("description").asText(null);
            throw new IllegalArgumentException(description == null || description.isBlank()
                    ? "No fue posible completar la operacion con Telegram"
                    : description);
        }
        return response;
    }

    private String normalizePublicBaseUrl(String value) {
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private String generateSecureSecret() {
        byte[] buffer = new byte[32];
        SECURE_RANDOM.nextBytes(buffer);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer);
    }
}
