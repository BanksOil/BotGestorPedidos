package com.pedidosagua.backend.order;

import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.customer.CustomerProfile;
import com.pedidosagua.backend.customer.CustomerProfileService;
import com.pedidosagua.backend.flavor.Flavor;
import com.pedidosagua.backend.flavor.FlavorRepository;
import com.pedidosagua.backend.notification.NotificationService;
import com.pedidosagua.backend.pricing.PricingSettingsService;
import com.pedidosagua.backend.user.User;
import com.pedidosagua.backend.user.UserRepository;
import com.pedidosagua.backend.user.UserRole;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final FlavorRepository flavorRepository;
    private final FlavorPreparationAssignmentRepository flavorPreparationAssignmentRepository;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final CustomerProfileService customerProfileService;
    private final PricingSettingsService pricingSettingsService;

    public List<OrderDtos.OrderResponse> findByStatus(OrderStatus status) {
        List<Order> orders = orderRepository.findByStatusOrderByCreatedAtDesc(status);

        return orders.stream()
                .map(this::toResponse)
                .toList();
    }

    public List<OrderDtos.AssignableUserResponse> findAssignableUsers() {
        return userRepository.findByActiveTrueAndRoleInOrderByNameAscEmailAsc(List.of(UserRole.OPERADOR, UserRole.USER)).stream()
                .map(user -> new OrderDtos.AssignableUserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole()
                ))
                .toList();
    }

    public List<OrderDtos.FlavorPreparationSummaryResponse> getFlavorPreparationSummary() {
        return orderRepository.findNewOrderFlavorPreparationSummary().stream()
                .map(this::toFlavorPreparationSummaryResponse)
                .toList();
    }

    public List<OrderDtos.FlavorPreparationSummaryResponse> getMyFlavorPreparationSummary(String currentUserEmail) {
        if (currentUserEmail == null || currentUserEmail.isBlank()) {
            return List.of();
        }

        return orderRepository.findNewOrderFlavorPreparationSummaryByAssignedUserEmail(currentUserEmail).stream()
                .map(this::toFlavorPreparationSummaryResponse)
                .toList();
    }

    public List<OrderDtos.DailySalesSummaryResponse> getDailyDeliveredSalesSummary() {
        return orderRepository.findDailyDeliveredSalesSummary().stream()
                .map(summary -> new OrderDtos.DailySalesSummaryResponse(
                        summary.getDeliveryDate(),
                        summary.getDeliveredOrders(),
                        summary.getTotalBottles(),
                        summary.getTotalAmount()
                ))
                .toList();
    }

    public OrderDtos.OrderResponse findById(Long id) {
        return orderRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
    }

    @Transactional
    public Order createConversationOrder(
            String customerName,
            MessagingChannel channel,
            String channelUserId,
            String channelContact,
            List<OrderDtos.ConversationOrderItem> items,
            OrderDtos.ConversationOrderLocation location
    ) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("No se puede confirmar un pedido vacío");
        }

        if (channelUserId == null || channelUserId.isBlank()) {
            throw new IllegalArgumentException("No fue posible identificar el canal del pedido");
        }

        CustomerProfile customerProfile = customerProfileService.resolveProfile(
                channel,
                channelUserId,
                channelContact,
                customerName
        );
        int totalBottles = items.stream().mapToInt(OrderDtos.ConversationOrderItem::quantity).sum();
        Order order = Order.builder()
                .customerName(customerName)
                .channel(channel == null ? MessagingChannel.WHATSAPP : channel)
                .channelUserId(channelUserId)
                .channelContact(channelContact == null || channelContact.isBlank() ? channelUserId : channelContact)
                .customerProfile(customerProfile)
                .status(OrderStatus.NEW)
                .totalBottles(totalBottles)
                .deliveryAddress(location == null ? null : location.deliveryAddress())
                .deliveryLatitude(location == null ? null : location.deliveryLatitude())
                .deliveryLongitude(location == null ? null : location.deliveryLongitude())
                .deliveryLocationSource(location == null ? null : location.deliveryLocationSource())
                .items(new ArrayList<>())
                .build();

        Order saved = orderRepository.save(order);
        saved.setOrderNumber("PED-" + String.format("%04d", saved.getId()));

        for (OrderDtos.ConversationOrderItem item : items) {
            Flavor flavor = item.flavorId() == null ? null : flavorRepository.findById(item.flavorId()).orElse(null);
            BigDecimal unitPrice = pricingSettingsService.resolveBottlePrice(
                    customerProfile.isPreferentialPricing(),
                    flavor != null ? flavor.getPrice() : BigDecimal.ZERO
            );
            saved.getItems().add(OrderItem.builder()
                    .order(saved)
                    .flavor(flavor)
                    .flavorNameSnapshot(item.flavorName())
                    .quantity(item.quantity())
                    .unitPriceSnapshot(unitPrice)
                    .build());
        }

        Order completed = orderRepository.save(saved);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificationService.sendNewOrderNotification(completed);
            }
        });
        return completed;
    }

    @Transactional
    public OrderDtos.OrderResponse deliver(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        if (order.getStatus() != OrderStatus.NEW) {
            throw new IllegalArgumentException("Solo se pueden entregar pedidos en estado NEW");
        }

        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(Instant.now());
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderDtos.OrderResponse updateAssignment(Long id, OrderDtos.UpdateOrderAssignmentRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));

        if (request.userId() == null) {
            order.setAssignedUser(null);
            return toResponse(orderRepository.save(order));
        }

        User assignedUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario asignado no encontrado"));

        if (!assignedUser.isActive()) {
            throw new IllegalArgumentException("Solo se puede asignar a usuarios activos");
        }

        if (assignedUser.getRole() != UserRole.OPERADOR && assignedUser.getRole() != UserRole.USER) {
            throw new IllegalArgumentException("Solo se puede asignar a usuarios OPERADOR o USER");
        }

        order.setAssignedUser(assignedUser);
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderDtos.OrderResponse updateCustomerPreference(Long id, OrderDtos.UpdateCustomerPreferenceRequest request) {
        if (request == null || request.preferentialPricing() == null) {
            throw new IllegalArgumentException("Debes indicar si el cliente usara precio preferencial");
        }

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));

        CustomerProfile customerProfile = order.getCustomerProfile();
        if (customerProfile == null) {
            customerProfile = customerProfileService.resolveProfile(
                    order.getChannel(),
                    order.getChannelUserId(),
                    order.getChannelContact(),
                    order.getCustomerName()
            );
            order.setCustomerProfile(customerProfile);
        }

        customerProfile.setPreferentialPricing(request.preferentialPricing());
        customerProfile.setChannelContact(order.getChannelContact());
        customerProfile.setCustomerName(order.getCustomerName());

        if (order.getStatus() == OrderStatus.NEW) {
            repricedOrder(order, customerProfile.isPreferentialPricing());
        }

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderDtos.FlavorPreparationSummaryResponse updateFlavorPreparationAssignment(
            Long flavorId,
            OrderDtos.UpdateFlavorPreparationAssignmentRequest request
    ) {
        Flavor flavor = flavorRepository.findById(flavorId)
                .orElseThrow(() -> new IllegalArgumentException("Sabor no encontrado"));

        FlavorPreparationAssignment assignment = flavorPreparationAssignmentRepository.findByFlavor_Id(flavorId)
                .orElse(null);

        if (request.userId() == null) {
            if (assignment != null) {
                flavorPreparationAssignmentRepository.delete(assignment);
            }
            return findFlavorPreparationSummary(flavor, null);
        }

        User assignedUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario asignado no encontrado"));

        if (!assignedUser.isActive()) {
            throw new IllegalArgumentException("Solo se puede asignar a usuarios activos");
        }

        if (assignedUser.getRole() != UserRole.OPERADOR && assignedUser.getRole() != UserRole.USER) {
            throw new IllegalArgumentException("Solo se puede asignar a usuarios OPERADOR o USER");
        }

        FlavorPreparationAssignment savedAssignment = flavorPreparationAssignmentRepository.save(
                assignment == null
                        ? FlavorPreparationAssignment.builder()
                                .flavor(flavor)
                                .user(assignedUser)
                                .build()
                        : updateFlavorPreparationAssignmentUser(assignment, assignedUser)
        );

        OrderDtos.FlavorPreparationSummaryResponse response = findFlavorPreparationSummary(flavor, savedAssignment);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificationService.sendFlavorPreparationAssignmentNotification(assignedUser, response);
            }
        });
        return response;
    }

    private FlavorPreparationAssignment updateFlavorPreparationAssignmentUser(
            FlavorPreparationAssignment assignment,
            User assignedUser
    ) {
        assignment.setUser(assignedUser);
        return assignment;
    }

    private OrderDtos.FlavorPreparationSummaryResponse findFlavorPreparationSummary(
            Flavor flavor,
            FlavorPreparationAssignment assignment
    ) {
        return getFlavorPreparationSummary().stream()
                .filter(summary -> flavor.getId().equals(summary.flavorId()))
                .findFirst()
                .orElseGet(() -> new OrderDtos.FlavorPreparationSummaryResponse(
                        flavor.getId(),
                        flavor.getName(),
                        flavor.getColorHex(),
                        0L,
                        assignment == null ? null : assignment.getUser().getId(),
                        assignment == null ? null : assignment.getUser().getName(),
                        assignment == null ? null : assignment.getUser().getEmail(),
                        assignment == null ? null : assignment.getUser().getRole()
                ));
    }

    private OrderDtos.FlavorPreparationSummaryResponse toFlavorPreparationSummaryResponse(
            OrderRepository.FlavorPreparationProjection summary
    ) {
        return new OrderDtos.FlavorPreparationSummaryResponse(
                summary.getFlavorId(),
                summary.getFlavorName(),
                summary.getColorHex(),
                summary.getTotalBottles(),
                summary.getAssignedUserId(),
                summary.getAssignedUserName(),
                summary.getAssignedUserEmail(),
                summary.getAssignedUserRole() == null ? null : UserRole.valueOf(summary.getAssignedUserRole())
        );
    }

    private OrderDtos.OrderResponse toResponse(Order order) {
        BigDecimal appliedBottlePrice = resolveAppliedBottlePrice(order);
        BigDecimal totalAmount = order.getItems().stream()
                .map(item -> item.getUnitPriceSnapshot().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderDtos.OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomerName(),
                order.getStatus().name(),
                order.getTotalBottles(),
                order.getCustomerProfile() != null && order.getCustomerProfile().isPreferentialPricing(),
                appliedBottlePrice,
                totalAmount,
                order.getAssignedUser() == null ? null : order.getAssignedUser().getId(),
                order.getAssignedUser() == null ? null : order.getAssignedUser().getName(),
                order.getAssignedUser() == null ? null : order.getAssignedUser().getEmail(),
                order.getDeliveryAddress(),
                order.getDeliveryLatitude(),
                order.getDeliveryLongitude(),
                order.getDeliveryLocationSource(),
                order.getCreatedAt(),
                order.getDeliveredAt(),
                order.getItems().stream()
                        .map(item -> new OrderDtos.OrderItemResponse(
                                item.getId(),
                                item.getFlavor() == null ? null : item.getFlavor().getId(),
                                item.getFlavorNameSnapshot(),
                                item.getQuantity(),
                                item.getUnitPriceSnapshot()
                        ))
                        .toList()
        );
    }

    public BigDecimal resolveBottlePriceForConversation(boolean preferentialPricing, BigDecimal fallbackPrice) {
        return pricingSettingsService.resolveBottlePrice(preferentialPricing, fallbackPrice);
    }

    private void repricedOrder(Order order, boolean preferentialPricing) {
        for (OrderItem item : order.getItems()) {
            BigDecimal fallbackPrice = item.getFlavor() != null
                    ? item.getFlavor().getPrice()
                    : item.getUnitPriceSnapshot();
            item.setUnitPriceSnapshot(pricingSettingsService.resolveBottlePrice(preferentialPricing, fallbackPrice));
        }
    }

    private BigDecimal resolveAppliedBottlePrice(Order order) {
        if (order.getItems().isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal candidate = order.getItems().get(0).getUnitPriceSnapshot();
        boolean allMatch = order.getItems().stream()
                .allMatch(item -> item.getUnitPriceSnapshot().compareTo(candidate) == 0);
        return allMatch ? candidate : null;
    }
}
