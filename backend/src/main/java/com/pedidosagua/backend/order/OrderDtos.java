package com.pedidosagua.backend.order;

import com.pedidosagua.backend.conversation.MessagingChannel;
import com.pedidosagua.backend.user.UserRole;
import java.math.BigDecimal;

public class OrderDtos {
    public record ConversationOrderItem(Long flavorId, String flavorName, Integer quantity) {
    }

    public record ConversationOrderLocation(
            String deliveryAddress,
            Double deliveryLatitude,
            Double deliveryLongitude,
            String deliveryLocationSource
    ) {
    }

    public record ConversationOrderRequest(
            String customerName,
            MessagingChannel channel,
            String channelUserId,
            String channelContact
    ) {
    }

    public record OrderItemResponse(
            Long id,
            Long flavorId,
            String flavorNameSnapshot,
            Integer quantity,
            BigDecimal unitPriceSnapshot
    ) {
    }

    public record OrderResponse(
            Long id,
            String orderNumber,
            String customerName,
            String status,
            Integer totalBottles,
            Boolean customerPreferentialPricing,
            BigDecimal appliedBottlePrice,
            BigDecimal totalAmount,
            Long assignedUserId,
            String assignedUserName,
            String assignedUserEmail,
            String deliveryAddress,
            Double deliveryLatitude,
            Double deliveryLongitude,
            String deliveryLocationSource,
            java.time.Instant createdAt,
            java.time.Instant deliveredAt,
            java.util.List<OrderItemResponse> items
    ) {
    }

    public record AssignableUserResponse(
            Long id,
            String name,
            String email,
            UserRole role
    ) {
    }

    public record UpdateOrderAssignmentRequest(Long userId) {
    }

    public record UpdateCustomerPreferenceRequest(Boolean preferentialPricing) {
    }

    public record FlavorPreparationSummaryResponse(
            Long flavorId,
            String flavorName,
            String colorHex,
            Long totalBottles,
            Long assignedUserId,
            String assignedUserName,
            String assignedUserEmail,
            UserRole assignedUserRole
    ) {
    }

    public record UpdateFlavorPreparationAssignmentRequest(Long userId) {
    }

    public record DailySalesSummaryResponse(
            String deliveryDate,
            Long deliveredOrders,
            Long totalBottles,
            BigDecimal totalAmount
    ) {
    }
}
