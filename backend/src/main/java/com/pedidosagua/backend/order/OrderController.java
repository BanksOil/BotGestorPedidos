package com.pedidosagua.backend.order;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    public List<OrderDtos.OrderResponse> findByStatus(@RequestParam OrderStatus status) {
        return orderService.findByStatus(status);
    }

    @GetMapping("/assignable-users")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public List<OrderDtos.AssignableUserResponse> findAssignableUsers() {
        return orderService.findAssignableUsers();
    }

    @GetMapping("/preparation/flavors")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public List<OrderDtos.FlavorPreparationSummaryResponse> getFlavorPreparationSummary() {
        return orderService.getFlavorPreparationSummary();
    }

    @GetMapping("/preparation/flavors/mine")
    @PreAuthorize("hasAnyRole('OPERADOR', 'USER')")
    public List<OrderDtos.FlavorPreparationSummaryResponse> getMyFlavorPreparationSummary(Authentication authentication) {
        return orderService.getMyFlavorPreparationSummary(authentication.getName());
    }

    @GetMapping("/sales/daily")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public List<OrderDtos.DailySalesSummaryResponse> getDailySalesSummary() {
        return orderService.getDailyDeliveredSalesSummary();
    }

    @GetMapping("/{id}")
    public OrderDtos.OrderResponse findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @PatchMapping("/{id}/deliver")
    public OrderDtos.OrderResponse deliver(@PathVariable Long id) {
        return orderService.deliver(id);
    }

    @PatchMapping("/{id}/assignment")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public OrderDtos.OrderResponse updateAssignment(
            @PathVariable Long id,
            @RequestBody OrderDtos.UpdateOrderAssignmentRequest request
    ) {
        return orderService.updateAssignment(id, request);
    }

    @PatchMapping("/{id}/customer-preference")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public OrderDtos.OrderResponse updateCustomerPreference(
            @PathVariable Long id,
            @RequestBody OrderDtos.UpdateCustomerPreferenceRequest request
    ) {
        return orderService.updateCustomerPreference(id, request);
    }

    @PatchMapping("/preparation/flavors/{flavorId}/assignment")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public OrderDtos.FlavorPreparationSummaryResponse updateFlavorPreparationAssignment(
            @PathVariable Long flavorId,
            @RequestBody OrderDtos.UpdateFlavorPreparationAssignmentRequest request
    ) {
        return orderService.updateFlavorPreparationAssignment(flavorId, request);
    }
}
