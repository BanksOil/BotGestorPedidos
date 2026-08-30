package com.pedidosagua.backend.route;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RoutingController {

    private final RoutingService routingService;

    @PostMapping("/suggested")
    public RoutingDtos.SuggestedRouteResponse buildSuggestedRoute(
            @Valid @RequestBody RoutingDtos.SuggestedRouteRequest request
    ) {
        return routingService.buildSuggestedRoute(request);
    }
}
