package com.pedidosagua.backend.conversation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedidosagua.backend.config.AppProperties;
import com.pedidosagua.backend.customer.CustomerProfileService;
import com.pedidosagua.backend.flavor.Flavor;
import com.pedidosagua.backend.flavor.FlavorService;
import com.pedidosagua.backend.order.OrderDtos;
import com.pedidosagua.backend.order.OrderService;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private static final String TELEGRAM_FLAVOR_TOGGLE = "flavor_toggle:";
    private static final String TELEGRAM_FLAVOR_CONFIRM = "flavor_confirm";
    private static final String TELEGRAM_FLAVOR_CLEAR = "flavor_clear";
    private static final String TELEGRAM_ADD_ANOTHER_YES = "add_another_yes";
    private static final String TELEGRAM_ADD_ANOTHER_NO = "add_another_no";
    private static final String TELEGRAM_ORDER_CONFIRM = "order_confirm";
    private static final String TELEGRAM_ORDER_EDIT = "order_edit";
    private static final String TELEGRAM_ORDER_CANCEL = "order_cancel";
    private static final String TELEGRAM_STYLE_SUCCESS = "success";
    private static final String TELEGRAM_STYLE_DANGER = "danger";
    private static final String TELEGRAM_STYLE_PRIMARY = "primary";
    private static final Locale MONEY_LOCALE = Locale.forLanguageTag("es-MX");

    private final ConversationSessionRepository sessionRepository;
    private final FlavorService flavorService;
    private final OrderService orderService;
    private final CustomerProfileService customerProfileService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public String processIncomingMessage(String whatsappUserId, String whatsappPhone, String text) {
        return processIncomingReply(new ConversationMessage(
                MessagingChannel.WHATSAPP,
                whatsappUserId,
                whatsappPhone,
                text,
                null,
                null
        )).text();
    }

    @Transactional
    public String processIncomingMessage(ConversationMessage message) {
        return processIncomingReply(message).text();
    }

    @Transactional
    public ConversationReply processIncomingReply(ConversationMessage message) {
        MessagingChannel channel = message.channel() == null ? MessagingChannel.WHATSAPP : message.channel();
        String channelUserId = message.channelUserId() == null ? "" : message.channelUserId().trim();
        String channelContact = message.channelContact() == null || message.channelContact().isBlank()
                ? channelUserId
                : message.channelContact().trim();
        String normalized = message.text() == null ? "" : message.text().trim();
        String lower = normalized.toLowerCase();
        String command = normalizeCommand(lower);
        IncomingLocation location = message.location();

        if (channelUserId.isBlank()) {
            return ConversationReply.text("No fue posible identificar tu conversacion.");
        }

        if ("cancelar".equals(command)) {
            sessionRepository.deleteByChannelAndChannelUserId(channel, channelUserId);
            return ConversationReply.text("Tu pedido fue cancelado.");
        }

        if ("pedido".equals(command) || "start".equals(command)) {
            startOrResetSession(channel, channelUserId);
            return ConversationReply.text("Hola. Vamos a registrar tu pedido.\n\nCual es tu nombre?");
        }

        ConversationSession session = getActiveSession(channel, channelUserId);
        if (session == null) {
            return ConversationReply.intro(buildWelcomePrompt(), channel == MessagingChannel.TELEGRAM);
        }

        if (channel == MessagingChannel.TELEGRAM && session.getCurrentState() == ConversationState.WAITING_FOR_FLAVOR) {
            return handleTelegramFlavorSelection(session, normalized);
        }
        if (channel == MessagingChannel.TELEGRAM && session.getCurrentState() == ConversationState.WAITING_ADD_ANOTHER) {
            return handleTelegramAddAnother(session, normalized);
        }
        if (channel == MessagingChannel.TELEGRAM && session.getCurrentState() == ConversationState.WAITING_CONFIRMATION) {
            return handleTelegramConfirmation(session, channelContact, normalized);
        }

        String response = switch (session.getCurrentState()) {
            case WAITING_FOR_NAME -> handleName(session, normalized);
            case WAITING_FOR_FLAVOR -> handleFlavor(session, normalized);
            case WAITING_FOR_QUANTITY -> handleQuantity(session, normalized);
            case WAITING_ADD_ANOTHER -> handleAddAnother(session, normalized);
            case WAITING_FOR_LOCATION -> handleLocation(session, channel, normalized, location);
            case WAITING_CONFIRMATION -> handleConfirmation(session, channelContact, normalized);
            default -> {
                startOrResetSession(channel, channelUserId);
                yield "Hola. Vamos a registrar tu pedido.\n\nCual es tu nombre?";
            }
        };

        if (channel == MessagingChannel.TELEGRAM
                && session.getCurrentState() == ConversationState.WAITING_FOR_FLAVOR
                && session.getSelectedFlavorId() == null) {
            return buildTelegramFlavorPickerReply(
                    readItems(session.getTemporaryItems()),
                    response,
                    false
            );
        }
        if (channel == MessagingChannel.TELEGRAM
                && session.getCurrentState() == ConversationState.WAITING_ADD_ANOTHER) {
            return buildTelegramAddAnotherReply(null, false);
        }
        if (channel == MessagingChannel.TELEGRAM
                && session.getCurrentState() == ConversationState.WAITING_FOR_LOCATION) {
            return buildTelegramLocationReply(null);
        }
        if (channel == MessagingChannel.TELEGRAM
                && session.getCurrentState() == ConversationState.WAITING_CONFIRMATION) {
            return buildTelegramConfirmationReply(session, null, false);
        }

        return ConversationReply.text(response);
    }

    private void startOrResetSession(MessagingChannel channel, String channelUserId) {
        ConversationSession session = sessionRepository.findByChannelAndChannelUserId(channel, channelUserId)
                .orElse(ConversationSession.builder()
                        .channel(channel)
                        .channelUserId(channelUserId)
                        .build());

        session.setCurrentState(ConversationState.WAITING_FOR_NAME);
        session.setCustomerName(null);
        session.setSelectedFlavorId(null);
        session.setTemporaryItems("[]");
        clearLocation(session);
        session.setLastInteractionAt(Instant.now());
        session.setExpiresAt(Instant.now().plus(appProperties.conversationSessionTtl()));
        sessionRepository.save(session);
    }

    private ConversationSession getActiveSession(MessagingChannel channel, String channelUserId) {
        ConversationSession session = sessionRepository.findByChannelAndChannelUserId(channel, channelUserId)
                .orElse(null);
        if (session == null) {
            return null;
        }
        if (session.getExpiresAt().isBefore(Instant.now())) {
            sessionRepository.delete(session);
            return null;
        }
        return session;
    }

    private String handleName(ConversationSession session, String text) {
        if (text.isBlank()) {
            return "Ingresa un nombre valido.";
        }
        session.setCustomerName(text);
        session.setCurrentState(ConversationState.WAITING_FOR_FLAVOR);
        touch(session);
        sessionRepository.save(session);
        return session.getChannel() == MessagingChannel.TELEGRAM
                ? "Selecciona tus sabores con los botones de abajo."
                : buildFlavorPrompt();
    }

    private String handleFlavor(ConversationSession session, String text) {
        List<Flavor> flavors = flavorService.findAll(false);
        int index;
        try {
            index = Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            return buildFlavorPrompt() + "\n\nSelecciona una opcion valida.";
        }

        if (index < 1 || index > flavors.size()) {
            return buildFlavorPrompt() + "\n\nSelecciona una opcion valida.";
        }

        session.setSelectedFlavorId(flavors.get(index - 1).getId());
        session.setCurrentState(ConversationState.WAITING_FOR_QUANTITY);
        touch(session);
        sessionRepository.save(session);
        return "Cuantas botellas deseas?";
    }

    private String handleQuantity(ConversationSession session, String text) {
        int quantity;
        try {
            quantity = Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            return "Debes ingresar una cantidad entera mayor que cero.";
        }

        if (quantity <= 0) {
            return "Debes ingresar una cantidad entera mayor que cero.";
        }

        List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());
        TemporaryOrderItem found = items.stream()
                .filter(item -> item.flavorId().equals(session.getSelectedFlavorId()))
                .findFirst()
                .orElseGet(() -> {
                    Flavor flavor = flavorService.findById(session.getSelectedFlavorId());
                    return new TemporaryOrderItem(flavor.getId(), flavor.getName(), 0);
                });

        items = new ArrayList<>(items);
        items.remove(found);
        items.add(new TemporaryOrderItem(found.flavorId(), found.flavorName(), quantity));

        session.setTemporaryItems(writeItems(items));

        TemporaryOrderItem pendingItem = items.stream()
                .filter(item -> item.quantity() == null || item.quantity() <= 0)
                .findFirst()
                .orElse(null);

        if (pendingItem != null) {
            session.setSelectedFlavorId(pendingItem.flavorId());
            touch(session);
            sessionRepository.save(session);
            return "Cuantas botellas deseas de " + pendingItem.flavorName() + "?";
        }

        session.setSelectedFlavorId(null);
        session.setCurrentState(ConversationState.WAITING_ADD_ANOTHER);
        touch(session);
        sessionRepository.save(session);
        return "Deseas agregar otro sabor?\n\n1. Si\n2. No";
    }

    private String handleAddAnother(ConversationSession session, String text) {
        if ("1".equals(text)) {
            session.setCurrentState(ConversationState.WAITING_FOR_FLAVOR);
            touch(session);
            sessionRepository.save(session);
            return session.getChannel() == MessagingChannel.TELEGRAM
                    ? "Selecciona los sabores adicionales con los botones de abajo."
                    : buildFlavorPrompt();
        }

        if ("2".equals(text)) {
            List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());
            if (items.isEmpty()) {
                return "No se puede confirmar un pedido vacio.";
            }
            session.setCurrentState(hasLocation(session)
                    ? ConversationState.WAITING_CONFIRMATION
                    : ConversationState.WAITING_FOR_LOCATION);
            touch(session);
            sessionRepository.save(session);
            return hasLocation(session)
                    ? buildSummary(session, items, true)
                    : buildLocationPrompt();
        }

        return "Respuesta invalida.\n\nDeseas agregar otro sabor?\n\n1. Si\n2. No";
    }

    private String handleLocation(
            ConversationSession session,
            MessagingChannel channel,
            String text,
            IncomingLocation location
    ) {
        if (location != null && location.latitude() != null && location.longitude() != null) {
            session.setDeliveryLatitude(location.latitude());
            session.setDeliveryLongitude(location.longitude());
            session.setDeliveryAddress(buildLocationLabel(location));
            session.setDeliveryLocationSource(channel.name() + "_LOCATION");
            session.setCurrentState(ConversationState.WAITING_CONFIRMATION);
            touch(session);
            sessionRepository.save(session);
            return buildSummary(session, readItems(session.getTemporaryItems()), true);
        }

        if (text.isBlank()) {
            return buildLocationPrompt();
        }

        session.setDeliveryAddress(text);
        session.setDeliveryLatitude(null);
        session.setDeliveryLongitude(null);
        session.setDeliveryLocationSource("TEXT_ADDRESS");
        session.setCurrentState(ConversationState.WAITING_CONFIRMATION);
        touch(session);
        sessionRepository.save(session);
        return buildSummary(session, readItems(session.getTemporaryItems()), true);
    }

    private String handleConfirmation(ConversationSession session, String channelContact, String text) {
        List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());
        if ("1".equals(text)) {
            return registerOrder(session, channelContact, items);
        }

        if ("2".equals(text)) {
            session.setCurrentState(ConversationState.WAITING_FOR_FLAVOR);
            session.setSelectedFlavorId(null);
            session.setTemporaryItems("[]");
            touch(session);
            sessionRepository.save(session);
            return session.getChannel() == MessagingChannel.TELEGRAM
                    ? "Conservamos tu nombre. Selecciona nuevamente tus sabores."
                    : "Conservamos tu nombre.\n\n" + buildFlavorPrompt();
        }

        if ("3".equals(text)) {
            sessionRepository.delete(session);
            return "Tu pedido fue cancelado.";
        }

        return buildSummary(session, items, true) +
                "\n\nSelecciona una opcion valida.";
    }

    private String buildFlavorPrompt() {
        List<Flavor> flavors = flavorService.findAll(false);
        if (flavors.isEmpty()) {
            return "Por ahora no hay sabores disponibles.";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("Selecciona un sabor.\n");
        builder.append("Escribe solo el numero de la opcion.\n\n");

        int leftColumnWidth = 0;
        for (int i = 0; i < flavors.size(); i += 2) {
            leftColumnWidth = Math.max(
                    leftColumnWidth,
                    formatFlavorOption(i + 1, flavors.get(i).getName()).length()
            );
        }
        leftColumnWidth += 4;

        for (int i = 0; i < flavors.size(); i += 2) {
            String left = formatFlavorOption(i + 1, flavors.get(i).getName());
            builder.append(padRight(left, leftColumnWidth));
            if (i + 1 < flavors.size()) {
                builder.append(formatFlavorOption(i + 2, flavors.get(i + 1).getName()));
            }
            if (i + 2 < flavors.size()) {
                builder.append("\n");
            }
        }

        builder.append("\n\nEjemplo: 3");
        return builder.toString();
    }

    private String buildWelcomePrompt() {
        return """
                Hola, soy FrutaMixBot y te guiare para realizar tu pedido.

                Escribe: Pedido
                para continuar.
                """;
    }

    private ConversationReply handleTelegramFlavorSelection(ConversationSession session, String text) {
        List<Flavor> flavors = flavorService.findAll(false);
        if (flavors.isEmpty()) {
            return ConversationReply.text("Por ahora no hay sabores disponibles.");
        }

        List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());
        Set<Long> selectedFlavorIds = new LinkedHashSet<>();
        items.forEach(item -> selectedFlavorIds.add(item.flavorId()));

        boolean replaceMessage = session.getCurrentState() == ConversationState.WAITING_FOR_FLAVOR
                && session.getChannel() == MessagingChannel.TELEGRAM
                && session.getSelectedFlavorId() == null
                && text != null
                && (text.startsWith(TELEGRAM_FLAVOR_TOGGLE)
                || TELEGRAM_FLAVOR_CONFIRM.equals(text)
                || TELEGRAM_FLAVOR_CLEAR.equals(text));

        if (text != null && text.startsWith(TELEGRAM_FLAVOR_TOGGLE)) {
            long flavorId = parseTelegramFlavorId(text.substring(TELEGRAM_FLAVOR_TOGGLE.length()));
            Flavor flavor = flavors.stream()
                    .filter(candidate -> candidate.getId().equals(flavorId))
                    .findFirst()
                    .orElse(null);
            if (flavor != null) {
                if (selectedFlavorIds.contains(flavorId)) {
                    selectedFlavorIds.remove(flavorId);
                    items = items.stream()
                            .filter(item -> !item.flavorId().equals(flavorId))
                            .toList();
                } else {
                    selectedFlavorIds.add(flavorId);
                    items = new ArrayList<>(items);
                    items.add(new TemporaryOrderItem(flavor.getId(), flavor.getName(), 0));
                }
                session.setTemporaryItems(writeItems(new ArrayList<>(items)));
                touch(session);
                sessionRepository.save(session);
            }
        } else if (TELEGRAM_FLAVOR_CLEAR.equals(text)) {
            session.setTemporaryItems("[]");
            session.setSelectedFlavorId(null);
            touch(session);
            sessionRepository.save(session);
            items = new ArrayList<>();
            selectedFlavorIds.clear();
        } else if (TELEGRAM_FLAVOR_CONFIRM.equals(text)) {
            if (items.isEmpty()) {
                return buildTelegramFlavorPickerReply(List.of(), "Selecciona al menos un sabor antes de confirmar.", true);
            }

            TemporaryOrderItem nextPendingItem = items.stream()
                    .filter(item -> item.quantity() == null || item.quantity() <= 0)
                    .findFirst()
                    .orElse(null);

            if (nextPendingItem == null) {
                session.setCurrentState(ConversationState.WAITING_ADD_ANOTHER);
                touch(session);
                sessionRepository.save(session);
                return buildTelegramAddAnotherReply("Tus sabores ya quedaron registrados.", false);
            }

            session.setSelectedFlavorId(nextPendingItem.flavorId());
            session.setCurrentState(ConversationState.WAITING_FOR_QUANTITY);
            touch(session);
            sessionRepository.save(session);
            return ConversationReply.text("Cuantas botellas deseas de " + nextPendingItem.flavorName() + "?");
        }

        return buildTelegramFlavorPickerReply(new ArrayList<>(items), null, replaceMessage);
    }

    private ConversationReply buildTelegramFlavorPickerReply(
            List<TemporaryOrderItem> items,
            String extraMessage,
            boolean replaceMessage
    ) {
        List<Flavor> flavors = flavorService.findAll(false);
        Set<Long> selectedFlavorIds = new LinkedHashSet<>();
        items.forEach(item -> selectedFlavorIds.add(item.flavorId()));

        StringBuilder message = new StringBuilder();
        message.append("\uD83E\uDDC3 Elige tus sabores\n");
        message.append("Toca cada boton para marcarlo y despues presiona \u2705 Confirmar seleccion.");

        if (!selectedFlavorIds.isEmpty()) {
            message.append("\n\n\uD83D\uDFE2 Seleccionados: ").append(selectedFlavorIds.size());

            int visibleItems = Math.min(items.size(), 6);
            for (int i = 0; i < visibleItems; i++) {
                message.append("\n\u2713 ").append(items.get(i).flavorName());
            }
            if (items.size() > 6) {
                message.append("\n... y ").append(items.size() - 6).append(" mas");
            }
        }

        if (extraMessage != null && !extraMessage.isBlank()) {
            message.append("\n\n\u2139\uFE0F ").append(extraMessage);
        }

        List<List<TelegramInlineKeyboardButton>> rows = new ArrayList<>();
        for (int i = 0; i < flavors.size(); i += 2) {
            List<TelegramInlineKeyboardButton> row = new ArrayList<>();
            row.add(buildFlavorButton(flavors.get(i), selectedFlavorIds.contains(flavors.get(i).getId())));
            if (i + 1 < flavors.size()) {
                row.add(buildFlavorButton(flavors.get(i + 1), selectedFlavorIds.contains(flavors.get(i + 1).getId())));
            }
            rows.add(row);
        }
        rows.add(List.of(new TelegramInlineKeyboardButton(
                "\u2705 Confirmar seleccion",
                TELEGRAM_FLAVOR_CONFIRM,
                TELEGRAM_STYLE_SUCCESS
        )));
        rows.add(List.of(new TelegramInlineKeyboardButton(
                "\uD83D\uDDD1\uFE0F Limpiar seleccion",
                TELEGRAM_FLAVOR_CLEAR,
                TELEGRAM_STYLE_DANGER
        )));

        return ConversationReply.telegramKeyboard(
                message.toString(),
                new TelegramInlineKeyboard(rows),
                replaceMessage
        );
    }

    private String buildSummary(ConversationSession session, List<TemporaryOrderItem> items, boolean includeNumericOptions) {
        int total = items.stream().mapToInt(TemporaryOrderItem::quantity).sum();
        BigDecimal unitPrice = resolvePreviewBottlePrice(session, items);
        BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(total));
        StringBuilder builder = new StringBuilder("Resumen de tu pedido:\n\n");
        builder.append("Nombre: ").append(session.getCustomerName()).append("\n\n");
        for (TemporaryOrderItem item : items) {
            builder.append(item.quantity()).append(" botellas de ").append(item.flavorName()).append("\n");
        }
        builder.append("\nTotal de botellas: ").append(total);
        builder.append("\nPrecio por botella: ").append(formatCurrency(unitPrice));
        builder.append("\nTotal a pagar: ").append(formatCurrency(totalAmount));
        builder.append("\nUbicacion: ")
                .append(session.getDeliveryAddress() == null || session.getDeliveryAddress().isBlank()
                        ? "Sin definir"
                        : session.getDeliveryAddress());
        if (includeNumericOptions) {
            builder.append("\n\nDeseas confirmar el pedido?\n\n1. Confirmar\n2. Corregir\n3. Cancelar");
        }
        return builder.toString();
    }

    private String buildLocationPrompt() {
        return """
                Comparte tu ubicacion en este chat o escribe tu direccion completa.

                Ejemplo:
                Calle, numero, colonia, referencia.
                """;
    }

    private ConversationReply buildTelegramLocationReply(String extraMessage) {
        StringBuilder message = new StringBuilder();
        message.append("\uD83D\uDCCD Comparte tu ubicacion\n");
        message.append("Usa el boton de abajo para enviarla automaticamente o escribe tu direccion completa en el chat.");

        if (extraMessage != null && !extraMessage.isBlank()) {
            message.append("\n\n\u2139\uFE0F ").append(extraMessage);
        }

        List<List<TelegramReplyKeyboardButton>> rows = List.of(
                List.of(new TelegramReplyKeyboardButton("\uD83D\uDCCD Compartir ubicacion", true))
        );

        return ConversationReply.telegramReplyKeyboard(
                message.toString(),
                new TelegramReplyKeyboard(
                        rows,
                        true,
                        true,
                        false,
                        "Escribe tu direccion si lo prefieres"
                )
        );
    }

    private ConversationReply handleTelegramAddAnother(ConversationSession session, String text) {
        if ("1".equals(text) || TELEGRAM_ADD_ANOTHER_YES.equals(text)) {
            session.setCurrentState(ConversationState.WAITING_FOR_FLAVOR);
            touch(session);
            sessionRepository.save(session);
            return buildTelegramFlavorPickerReply(
                    readItems(session.getTemporaryItems()),
                    "Selecciona los sabores adicionales que deseas agregar.",
                    false
            );
        }

        if ("2".equals(text) || TELEGRAM_ADD_ANOTHER_NO.equals(text)) {
            List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());
            if (items.isEmpty()) {
                return ConversationReply.text("No se puede confirmar un pedido vacio.");
            }
            session.setCurrentState(hasLocation(session)
                    ? ConversationState.WAITING_CONFIRMATION
                    : ConversationState.WAITING_FOR_LOCATION);
            touch(session);
            sessionRepository.save(session);
            return hasLocation(session)
                    ? buildTelegramConfirmationReply(session, null, false)
                    : buildTelegramLocationReply(null);
        }

        return buildTelegramAddAnotherReply("Selecciona una opcion valida.", false);
    }

    private ConversationReply handleTelegramConfirmation(
            ConversationSession session,
            String channelContact,
            String text
    ) {
        List<TemporaryOrderItem> items = readItems(session.getTemporaryItems());

        if ("1".equals(text) || TELEGRAM_ORDER_CONFIRM.equals(text)) {
            return ConversationReply.text(registerOrder(session, channelContact, items));
        }

        if ("2".equals(text) || TELEGRAM_ORDER_EDIT.equals(text)) {
            session.setCurrentState(ConversationState.WAITING_FOR_FLAVOR);
            session.setSelectedFlavorId(null);
            session.setTemporaryItems("[]");
            touch(session);
            sessionRepository.save(session);
            return buildTelegramFlavorPickerReply(
                    List.of(),
                    "Conservamos tu nombre. Selecciona nuevamente tus sabores.",
                    false
            );
        }

        if ("3".equals(text) || TELEGRAM_ORDER_CANCEL.equals(text)) {
            sessionRepository.delete(session);
            return ConversationReply.text("Tu pedido fue cancelado.");
        }

        return buildTelegramConfirmationReply(session, "Selecciona una opcion valida.", false);
    }

    private boolean hasLocation(ConversationSession session) {
        return (session.getDeliveryAddress() != null && !session.getDeliveryAddress().isBlank())
                || (session.getDeliveryLatitude() != null && session.getDeliveryLongitude() != null);
    }

    private void clearLocation(ConversationSession session) {
        session.setDeliveryAddress(null);
        session.setDeliveryLatitude(null);
        session.setDeliveryLongitude(null);
        session.setDeliveryLocationSource(null);
    }

    private String buildLocationLabel(IncomingLocation location) {
        StringBuilder builder = new StringBuilder();
        if (location.name() != null && !location.name().isBlank()) {
            builder.append(location.name().trim());
        }
        if (location.address() != null && !location.address().isBlank()) {
            if (builder.length() > 0) {
                builder.append(" - ");
            }
            builder.append(location.address().trim());
        }
        if (builder.length() == 0 && location.latitude() != null && location.longitude() != null) {
            builder.append(location.latitude()).append(", ").append(location.longitude());
        }
        return builder.toString();
    }

    private void touch(ConversationSession session) {
        session.setLastInteractionAt(Instant.now());
        session.setExpiresAt(Instant.now().plus(appProperties.conversationSessionTtl()));
    }

    private String normalizeCommand(String value) {
        if (value == null || value.isBlank() || !value.startsWith("/")) {
            return value;
        }

        int spaceIndex = value.indexOf(' ');
        String command = spaceIndex >= 0 ? value.substring(1, spaceIndex) : value.substring(1);
        int mentionIndex = command.indexOf('@');
        if (mentionIndex >= 0) {
            command = command.substring(0, mentionIndex);
        }
        return command;
    }

    private List<TemporaryOrderItem> readItems(String raw) {
        try {
            if (raw == null || raw.isBlank()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception exception) {
            return new ArrayList<>();
        }
    }

    private String writeItems(List<TemporaryOrderItem> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (Exception exception) {
            throw new IllegalStateException("No fue posible serializar la sesion");
        }
    }

    private String formatFlavorOption(int index, String name) {
        return index + ". " + name;
    }

    private String padRight(String value, int length) {
        if (value.length() >= length) {
            return value + "  ";
        }
        return value + " ".repeat(length - value.length());
    }

    private long parseTelegramFlavorId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            return Long.MIN_VALUE;
        }
    }

    private ConversationReply buildTelegramAddAnotherReply(String extraMessage, boolean replaceMessage) {
        StringBuilder message = new StringBuilder();
        message.append("\uD83E\uDDC3 Tus sabores ya quedaron registrados.\n");
        message.append("Deseas agregar otro sabor?");
        if (extraMessage != null && !extraMessage.isBlank()) {
            message.append("\n\n\u2139\uFE0F ").append(extraMessage);
        }

        List<List<TelegramInlineKeyboardButton>> rows = List.of(
                List.of(
                        new TelegramInlineKeyboardButton(
                                "\u2705 Si, agregar otro",
                                TELEGRAM_ADD_ANOTHER_YES,
                                TELEGRAM_STYLE_SUCCESS
                        ),
                        new TelegramInlineKeyboardButton(
                                "\u27A1\uFE0F Continuar",
                                TELEGRAM_ADD_ANOTHER_NO,
                                TELEGRAM_STYLE_PRIMARY
                        )
                )
        );

        return ConversationReply.telegramKeyboard(
                message.toString(),
                new TelegramInlineKeyboard(rows),
                replaceMessage
        );
    }

    private ConversationReply buildTelegramConfirmationReply(
            ConversationSession session,
            String extraMessage,
            boolean replaceMessage
    ) {
        StringBuilder message = new StringBuilder();
        message.append(buildSummary(
                session,
                readItems(session.getTemporaryItems()),
                false
        ));
        message.append("\n\nUsa los botones para confirmar tu pedido.");

        if (extraMessage != null && !extraMessage.isBlank()) {
            message.append("\n\n\u2139\uFE0F ").append(extraMessage);
        }

        List<List<TelegramInlineKeyboardButton>> rows = List.of(
                List.of(new TelegramInlineKeyboardButton(
                        "\u2705 Confirmar pedido",
                        TELEGRAM_ORDER_CONFIRM,
                        TELEGRAM_STYLE_SUCCESS
                )),
                List.of(new TelegramInlineKeyboardButton(
                        "\u270F\uFE0F Corregir sabores",
                        TELEGRAM_ORDER_EDIT,
                        TELEGRAM_STYLE_PRIMARY
                )),
                List.of(new TelegramInlineKeyboardButton(
                        "\u274C Cancelar pedido",
                        TELEGRAM_ORDER_CANCEL,
                        TELEGRAM_STYLE_DANGER
                ))
        );

        return ConversationReply.telegramKeyboard(
                message.toString(),
                new TelegramInlineKeyboard(rows),
                replaceMessage
        );
    }

    private TelegramInlineKeyboardButton buildFlavorButton(Flavor flavor, boolean selected) {
        String label = selected ? "\u2713 " + flavor.getName() : flavor.getName();
        return new TelegramInlineKeyboardButton(
                label,
                TELEGRAM_FLAVOR_TOGGLE + flavor.getId(),
                selected ? TELEGRAM_STYLE_PRIMARY : null
        );
    }

    private String registerOrder(
            ConversationSession session,
            String channelContact,
            List<TemporaryOrderItem> items
    ) {
        var orderItems = items.stream()
                .map(item -> new OrderDtos.ConversationOrderItem(item.flavorId(), item.flavorName(), item.quantity()))
                .toList();
        var location = new OrderDtos.ConversationOrderLocation(
                session.getDeliveryAddress(),
                session.getDeliveryLatitude(),
                session.getDeliveryLongitude(),
                session.getDeliveryLocationSource()
        );

        var order = orderService.createConversationOrder(
                session.getCustomerName(),
                session.getChannel(),
                session.getChannelUserId(),
                channelContact,
                orderItems,
                location
        );

        sessionRepository.delete(session);
        BigDecimal totalAmount = order.getItems().stream()
                .map(item -> item.getUnitPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal appliedBottlePrice = resolveAppliedBottlePrice(order.getItems());
        StringBuilder message = new StringBuilder("Tu pedido fue registrado correctamente.");
        message.append("\n\nNumero de pedido: ").append(order.getOrderNumber());
        if (appliedBottlePrice != null) {
            message.append("\nPrecio por botella: ").append(formatCurrency(appliedBottlePrice));
        }
        message.append("\nTotal a pagar: ").append(formatCurrency(totalAmount));
        return message.toString();
    }

    private BigDecimal resolvePreviewBottlePrice(ConversationSession session, List<TemporaryOrderItem> items) {
        boolean preferentialPricing = customerProfileService.hasPreferentialPricing(
                session.getChannel(),
                session.getChannelUserId()
        );

        for (TemporaryOrderItem item : items) {
            if (item.flavorId() == null) {
                continue;
            }

            Flavor flavor = null;
            try {
                flavor = flavorService.findById(item.flavorId());
            } catch (IllegalArgumentException ignored) {
            }

            return orderService.resolveBottlePriceForConversation(
                    preferentialPricing,
                    flavor != null ? flavor.getPrice() : BigDecimal.ZERO
            );
        }

        return orderService.resolveBottlePriceForConversation(preferentialPricing, BigDecimal.ZERO);
    }

    private BigDecimal resolveAppliedBottlePrice(List<com.pedidosagua.backend.order.OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal candidate = items.get(0).getUnitPriceSnapshot();
        boolean allMatch = items.stream()
                .allMatch(item -> item.getUnitPriceSnapshot().compareTo(candidate) == 0);
        return allMatch ? candidate : null;
    }

    private String formatCurrency(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(MONEY_LOCALE).format(amount);
    }
}
