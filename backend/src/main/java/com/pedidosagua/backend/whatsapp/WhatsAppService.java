package com.pedidosagua.backend.whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.pedidosagua.backend.conversation.ConversationMessage;
import com.pedidosagua.backend.conversation.ConversationService;
import com.pedidosagua.backend.conversation.IncomingLocation;
import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.messaging.MessagingConfig;
import com.pedidosagua.backend.messaging.MessagingConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
@RequiredArgsConstructor
public class WhatsAppService {

    private final MessagingConfigService messagingConfigService;
    private final ProcessedWhatsAppMessageRepository processedRepository;
    private final ConversationService conversationService;
    private final RestTemplate restTemplate = new RestTemplate();

    public String verifyWebhook(String mode, String verifyToken, String challenge) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.WHATSAPP);
        if ("subscribe".equals(mode)
                && config.isEnabled()
                && verifyToken != null
                && verifyToken.equals(config.getWhatsappVerifyToken())) {
            return challenge;
        }
        throw new IllegalArgumentException("Token de verificacion invalido");
    }

    public void processWebhook(JsonNode payload) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.WHATSAPP);
        if (!config.isEnabled()) {
            log.info("Webhook de WhatsApp ignorado porque el canal esta deshabilitado");
            return;
        }

        JsonNode entries = payload.path("entry");
        if (!entries.isArray()) {
            return;
        }

        for (JsonNode entry : entries) {
            JsonNode changes = entry.path("changes");
            for (JsonNode change : changes) {
                JsonNode messages = change.path("value").path("messages");
                for (JsonNode message : messages) {
                    handleMessage(message);
                }
            }
        }
    }

    public void sendTextMessage(String to, String body) {
        MessagingConfig config = messagingConfigService.getEntity(MessagingChannel.WHATSAPP);
        if (!config.isEnabled()) {
            log.info("Envio WhatsApp omitido porque el canal esta deshabilitado");
            return;
        }

        if (config.getWhatsappAccessToken() == null || config.getWhatsappPhoneNumberId() == null) {
            log.warn("No hay credenciales WhatsApp configuradas, se omite envio real");
            return;
        }

        String url = "https://graph.facebook.com/" + config.getWhatsappApiVersion() +
                "/" + config.getWhatsappPhoneNumberId() + "/messages";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(config.getWhatsappAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);

        String payload = """
                {
                  "messaging_product": "whatsapp",
                  "to": "%s",
                  "type": "text",
                  "text": {
                    "preview_url": false,
                    "body": %s
                  }
                }
                """.formatted(to, quote(body));

        restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(payload, headers), String.class);
    }

    private void handleMessage(JsonNode message) {
        String messageId = message.path("id").asText();
        String from = message.path("from").asText();
        String type = message.path("type").asText("");
        String text = "text".equals(type) ? message.path("text").path("body").asText("") : "";
        IncomingLocation location = readLocation(message, type);

        if (messageId.isBlank() || from.isBlank()) {
            return;
        }

        if (text.isBlank() && location == null) {
            return;
        }

        if (processedRepository.existsByWhatsappMessageId(messageId)) {
            return;
        }

        processedRepository.save(ProcessedWhatsAppMessage.builder()
                .whatsappMessageId(messageId)
                .build());

        String response = conversationService.processIncomingMessage(new ConversationMessage(
                MessagingChannel.WHATSAPP,
                from,
                from,
                text,
                location,
                null
        ));
        sendTextMessage(from, response);
    }

    private IncomingLocation readLocation(JsonNode message, String type) {
        if (!"location".equals(type)) {
            return null;
        }

        JsonNode location = message.path("location");
        if (location.isMissingNode()) {
            return null;
        }

        double latitude = location.path("latitude").asDouble(Double.NaN);
        double longitude = location.path("longitude").asDouble(Double.NaN);
        if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
            return null;
        }

        String address = location.path("address").asText(null);
        String name = location.path("name").asText(null);
        return new IncomingLocation(latitude, longitude, address, name);
    }

    private String quote(String value) {
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n") + "\"";
    }
}
