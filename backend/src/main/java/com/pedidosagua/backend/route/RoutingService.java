package com.pedidosagua.backend.route;

import com.pedidosagua.backend.config.AppProperties;
import com.pedidosagua.backend.order.Order;
import com.pedidosagua.backend.order.OrderRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@Slf4j
public class RoutingService {

    private final OrderRepository orderRepository;
    private final AppProperties appProperties;
    private final RestClient restClient;

    public RoutingService(OrderRepository orderRepository, AppProperties appProperties) {
        this.orderRepository = orderRepository;
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(15000);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(appProperties.routingBaseUrl())
                .defaultHeader("User-Agent", appProperties.routingUserAgent())
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public RoutingDtos.SuggestedRouteResponse buildSuggestedRoute(RoutingDtos.SuggestedRouteRequest request) {
        if (!appProperties.routingEnabled()) {
            throw new IllegalStateException("El servicio de ruteo no esta habilitado en el backend");
        }

        List<Order> requestedOrders = resolveRequestedOrders(request.orderIds());
        List<Order> routableOrders = requestedOrders.stream()
                .filter(this::hasCoordinates)
                .toList();

        if (routableOrders.isEmpty()) {
            throw new IllegalArgumentException("Los pedidos seleccionados no tienen coordenadas validas para generar la ruta");
        }

        RoutePoint origin = parseOrigin(request.originLatitude(), request.originLongitude());
        List<RoutePoint> routingPoints = new ArrayList<>();
        if (origin != null) {
            routingPoints.add(origin);
        }
        routableOrders.forEach(order -> routingPoints.add(RoutePoint.fromOrder(order)));

        List<List<Double>> durations = fetchDurationMatrix(routingPoints);
        List<Integer> orderedPointIndexes = optimizeOrderIndexes(durations, routingPoints, origin != null);

        List<Order> orderedOrders = orderedPointIndexes.stream()
                .map(index -> routableOrders.get(origin == null ? index : index - 1))
                .toList();

        List<RoutePoint> routePathPoints = new ArrayList<>();
        if (origin != null) {
            routePathPoints.add(origin);
        }
        orderedOrders.forEach(order -> routePathPoints.add(RoutePoint.fromOrder(order)));

        RouteData routeData = buildRouteData(routePathPoints);

        return new RoutingDtos.SuggestedRouteResponse(
                origin != null,
                requestedOrders.size(),
                orderedOrders.size(),
                requestedOrders.size() - orderedOrders.size(),
                routeData.totalDistanceMeters(),
                routeData.totalDurationSeconds(),
                routeData.geometry(),
                toStopResponses(orderedOrders)
        );
    }

    private List<Order> resolveRequestedOrders(List<Long> orderIds) {
        Map<Long, Order> foundOrders = new HashMap<>();
        orderRepository.findAllById(orderIds).forEach(order -> foundOrders.put(order.getId(), order));

        List<Order> requestedOrders = orderIds.stream()
                .map(foundOrders::get)
                .filter(Objects::nonNull)
                .toList();

        if (requestedOrders.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron pedidos validos para generar la ruta");
        }

        return requestedOrders;
    }

    private RoutePoint parseOrigin(Double latitude, Double longitude) {
        if (latitude == null && longitude == null) {
            return null;
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("La ubicacion inicial requiere latitud y longitud");
        }
        return new RoutePoint(latitude, longitude);
    }

    private boolean hasCoordinates(Order order) {
        return order.getDeliveryLatitude() != null && order.getDeliveryLongitude() != null;
    }

    private List<List<Double>> fetchDurationMatrix(List<RoutePoint> points) {
        if (points.size() == 1) {
            return List.of(List.of(0.0));
        }

        String coordinates = encodeCoordinates(points);
        String path = "/table/v1/" + appProperties.routingProfile() + "/" + coordinates
                + "?annotations=duration&fallback_speed=8.33&fallback_coordinate=input";

        try {
            OsrmTableResponse response = restClient.get()
                    .uri(path)
                    .retrieve()
                    .body(OsrmTableResponse.class);

            if (response == null || response.durations() == null || !"Ok".equalsIgnoreCase(response.code())) {
                log.warn("OSRM no devolvio una matriz valida, se usara una matriz estimada local");
                return buildFallbackDurationMatrix(points);
            }

            return response.durations();
        } catch (RuntimeException exception) {
            log.warn("No fue posible consultar la matriz de OSRM, se usara una matriz estimada local", exception);
            return buildFallbackDurationMatrix(points);
        }
    }

    private List<Integer> optimizeOrderIndexes(
            List<List<Double>> durations,
            List<RoutePoint> points,
            boolean hasOrigin
    ) {
        List<Integer> remaining = new ArrayList<>();
        for (int index = hasOrigin ? 1 : 0; index < points.size(); index++) {
            remaining.add(index);
        }

        List<Integer> ordered = new ArrayList<>();
        if (remaining.isEmpty()) {
            return ordered;
        }

        int currentIndex;
        if (hasOrigin) {
            currentIndex = 0;
        } else {
            currentIndex = remaining.remove(0);
            ordered.add(currentIndex);
        }

        while (!remaining.isEmpty()) {
            int selectedCurrentIndex = currentIndex;
            int nextIndex = remaining.stream()
                    .min(Comparator.comparingDouble(candidate ->
                            travelCost(durations, points, selectedCurrentIndex, candidate)))
                    .orElseThrow();

            ordered.add(nextIndex);
            remaining.remove(Integer.valueOf(nextIndex));
            currentIndex = nextIndex;
        }

        return ordered;
    }

    private double travelCost(
            List<List<Double>> durations,
            List<RoutePoint> points,
            int fromIndex,
            int toIndex
    ) {
        Double duration = durations.get(fromIndex).get(toIndex);
        if (duration != null && duration > 0) {
            return duration;
        }
        return haversineDistanceKm(points.get(fromIndex), points.get(toIndex)) * 90.0;
    }

    private RouteData buildRouteData(List<RoutePoint> points) {
        if (points.isEmpty()) {
            return new RouteData(0.0, 0.0, List.of());
        }
        if (points.size() == 1) {
            return new RouteData(
                    0.0,
                    0.0,
                    List.of(new RoutingDtos.RoutePointResponse(points.get(0).latitude(), points.get(0).longitude()))
            );
        }

        String coordinates = encodeCoordinates(points);
        String path = "/route/v1/" + appProperties.routingProfile() + "/" + coordinates
                + "?overview=full&geometries=geojson&steps=false";

        try {
            OsrmRouteResponse response = restClient.get()
                    .uri(path)
                    .retrieve()
                    .body(OsrmRouteResponse.class);

            if (response == null
                    || response.routes() == null
                    || response.routes().isEmpty()
                    || !"Ok".equalsIgnoreCase(response.code())) {
                log.warn("OSRM no devolvio una ruta valida, se usara una geometria estimada local");
                return buildFallbackRouteData(points);
            }

            OsrmRoute route = response.routes().get(0);
            List<RoutingDtos.RoutePointResponse> geometry = route.geometry() == null
                    ? List.of()
                    : route.geometry().coordinates().stream()
                    .filter(point -> point.size() >= 2)
                    .map(point -> new RoutingDtos.RoutePointResponse(point.get(1), point.get(0)))
                    .toList();

            return geometry.isEmpty()
                    ? buildFallbackRouteData(points)
                    : new RouteData(route.distance(), route.duration(), geometry);
        } catch (RuntimeException exception) {
            log.warn("No fue posible consultar la ruta de OSRM, se usara una geometria estimada local", exception);
            return buildFallbackRouteData(points);
        }
    }

    private List<List<Double>> buildFallbackDurationMatrix(List<RoutePoint> points) {
        List<List<Double>> matrix = new ArrayList<>();
        for (int fromIndex = 0; fromIndex < points.size(); fromIndex++) {
            List<Double> row = new ArrayList<>();
            for (int toIndex = 0; toIndex < points.size(); toIndex++) {
                if (fromIndex == toIndex) {
                    row.add(0.0);
                    continue;
                }
                double distanceKm = haversineDistanceKm(points.get(fromIndex), points.get(toIndex));
                row.add(distanceKm * 90.0);
            }
            matrix.add(row);
        }
        return matrix;
    }

    private RouteData buildFallbackRouteData(List<RoutePoint> points) {
        if (points.isEmpty()) {
            return new RouteData(0.0, 0.0, List.of());
        }

        double totalDistanceMeters = 0.0;
        double totalDurationSeconds = 0.0;
        List<RoutingDtos.RoutePointResponse> geometry = points.stream()
                .map(point -> new RoutingDtos.RoutePointResponse(point.latitude(), point.longitude()))
                .toList();

        for (int index = 1; index < points.size(); index++) {
            double distanceKm = haversineDistanceKm(points.get(index - 1), points.get(index));
            totalDistanceMeters += distanceKm * 1000.0;
            totalDurationSeconds += distanceKm * 90.0;
        }

        return new RouteData(totalDistanceMeters, totalDurationSeconds, geometry);
    }

    private List<RoutingDtos.RouteStopResponse> toStopResponses(List<Order> orderedOrders) {
        List<RoutingDtos.RouteStopResponse> stops = new ArrayList<>();
        for (int index = 0; index < orderedOrders.size(); index++) {
            Order order = orderedOrders.get(index);
            stops.add(new RoutingDtos.RouteStopResponse(
                    index + 1,
                    order.getId(),
                    order.getOrderNumber(),
                    order.getCustomerName(),
                    order.getDeliveryAddress(),
                    order.getDeliveryLatitude(),
                    order.getDeliveryLongitude(),
                    order.getTotalBottles()
            ));
        }
        return stops;
    }

    private String encodeCoordinates(List<RoutePoint> points) {
        return points.stream()
                .map(point -> point.longitude() + "," + point.latitude())
                .reduce((left, right) -> left + ";" + right)
                .orElseThrow();
    }

    private double haversineDistanceKm(RoutePoint start, RoutePoint end) {
        double earthRadiusKm = 6371.0;
        double latDistance = Math.toRadians(end.latitude() - start.latitude());
        double lonDistance = Math.toRadians(end.longitude() - start.longitude());
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(start.latitude()))
                * Math.cos(Math.toRadians(end.latitude()))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private record RoutePoint(Double latitude, Double longitude) {
        private static RoutePoint fromOrder(Order order) {
            return new RoutePoint(order.getDeliveryLatitude(), order.getDeliveryLongitude());
        }
    }

    private record RouteData(
            Double totalDistanceMeters,
            Double totalDurationSeconds,
            List<RoutingDtos.RoutePointResponse> geometry
    ) {
    }

    private record OsrmTableResponse(
            String code,
            List<List<Double>> durations
    ) {
    }

    private record OsrmRouteResponse(
            String code,
            List<OsrmRoute> routes
    ) {
    }

    private record OsrmRoute(
            Double distance,
            Double duration,
            OsrmGeometry geometry
    ) {
    }

    private record OsrmGeometry(
            String type,
            List<List<Double>> coordinates
    ) {
    }
}
