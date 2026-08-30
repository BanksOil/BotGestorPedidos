package com.pedidosagua.backend.notification;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.MulticastMessage;
import com.pedidosagua.backend.config.AppProperties;
import com.pedidosagua.backend.device.DeviceService;
import com.pedidosagua.backend.order.Order;
import com.pedidosagua.backend.order.OrderDtos;
import com.pedidosagua.backend.user.User;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationService {

    private final AppProperties appProperties;
    private final DeviceService deviceService;
    private FirebaseMessaging firebaseMessaging;

    @PostConstruct
    void init() {
        if (appProperties.mockNotifications()) {
            return;
        }

        try {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(resolveCredentials())
                    .build();

            FirebaseApp app = FirebaseApp.initializeApp(options);
            firebaseMessaging = FirebaseMessaging.getInstance(app);
        } catch (Exception exception) {
            log.error("No fue posible inicializar Firebase. Se usara modo mock.", exception);
        }
    }

    private GoogleCredentials resolveCredentials() throws Exception {
        String serviceAccountFile = appProperties.fcmServiceAccountFile();
        if (serviceAccountFile != null && !serviceAccountFile.isBlank()) {
            try (FileInputStream stream = new FileInputStream(serviceAccountFile)) {
                return GoogleCredentials.fromStream(stream);
            }
        }

        String json = """
                {
                  "type": "service_account",
                  "project_id": "%s",
                  "private_key": "%s",
                  "client_email": "%s"
                }
                """.formatted(
                appProperties.fcmProjectId(),
                appProperties.fcmPrivateKey() == null ? "" : appProperties.fcmPrivateKey().replace("\\n", "\n"),
                appProperties.fcmClientEmail()
        );

        return GoogleCredentials.fromStream(
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))
        );
    }

    public void sendNewOrderNotification(Order order) {
        List<String> tokens = deviceService.findActive().stream()
                .map(device -> device.getToken())
                .toList();

        sendNotification(
                tokens,
                "Nuevo pedido",
                order.getOrderNumber() + " · " + order.getCustomerName() + "\n" + order.getTotalBottles() + " botellas",
                Map.of(
                        "type", "NEW_ORDER",
                        "orderId", String.valueOf(order.getId()),
                        "orderNumber", order.getOrderNumber() == null ? "" : order.getOrderNumber()
                ),
                "nuevos_pedidos",
                "Mock FCM -> %s · %s / %s botellas".formatted(
                        order.getOrderNumber(),
                        order.getCustomerName(),
                        order.getTotalBottles()
                )
        );
    }

    public void sendFlavorPreparationAssignmentNotification(
            User assignedUser,
            OrderDtos.FlavorPreparationSummaryResponse summary
    ) {
        if (assignedUser == null || assignedUser.getId() == null || summary == null) {
            return;
        }

        List<String> tokens = deviceService.findActiveByUserId(assignedUser.getId()).stream()
                .map(device -> device.getToken())
                .toList();

        long totalBottles = summary.totalBottles() == null ? 0L : summary.totalBottles();
        String flavorName = summary.flavorName() == null ? "Sabor" : summary.flavorName();

        sendNotification(
                tokens,
                "Elaboracion asignada",
                "Prepara " + totalBottles + " botellas de " + flavorName,
                Map.of(
                        "type", "FLAVOR_ASSIGNMENT",
                        "flavorId", String.valueOf(summary.flavorId() == null ? 0L : summary.flavorId()),
                        "flavorName", flavorName,
                        "totalBottles", String.valueOf(totalBottles)
                ),
                "asignaciones_elaboracion",
                "Mock FCM -> asignacion para %s: %s / %s botellas".formatted(
                        assignedUser.getEmail(),
                        flavorName,
                        totalBottles
                )
        );
    }

    private void sendNotification(
            List<String> tokens,
            String title,
            String body,
            Map<String, String> data,
            String channelId,
            String mockMessage
    ) {
        if (tokens.isEmpty()) {
            return;
        }

        if (appProperties.mockNotifications() || firebaseMessaging == null) {
            log.info(mockMessage);
            return;
        }

        try {
            MulticastMessage.Builder builder = MulticastMessage.builder()
                    .addAllTokens(tokens)
                    .setNotification(com.google.firebase.messaging.Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    .setAndroidConfig(AndroidConfig.builder()
                            .setPriority(AndroidConfig.Priority.HIGH)
                            .setNotification(AndroidNotification.builder()
                                    .setChannelId(channelId)
                                    .setSound("default")
                                    .build())
                            .build());

            data.forEach(builder::putData);

            firebaseMessaging.sendEachForMulticast(builder.build());
        } catch (Exception exception) {
            log.error("Error al enviar notificacion FCM", exception);
        }
    }
}
