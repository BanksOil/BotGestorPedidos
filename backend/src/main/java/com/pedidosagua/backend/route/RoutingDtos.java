package com.pedidosagua.backend.route;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class RoutingDtos {
    public record SuggestedRouteRequest(
            @NotEmpty List<Long> orderIds,
            Double originLatitude,
            Double originLongitude
    ) {
    }

    public record RoutePointResponse(
            Double latitude,
            Double longitude
    ) {
    }

    public record RouteStopResponse(
            Integer sequence,
            Long orderId,
            String orderNumber,
            String customerName,
            String deliveryAddress,
            Double deliveryLatitude,
            Double deliveryLongitude,
            Integer totalBottles
    ) {
    }

    public record SuggestedRouteResponse(
            boolean originIncluded,
            Integer requestedOrders,
            Integer routableOrders,
            Integer omittedOrders,
            Double totalDistanceMeters,
            Double totalDurationSeconds,
            List<RoutePointResponse> geometry,
            List<RouteStopResponse> stops
    ) {
    }
}
