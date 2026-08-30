package com.pedidosagua.backend.pricing;

import com.pedidosagua.backend.pricing.PricingDtos.UpdateBottlePricingSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pricing")
@RequiredArgsConstructor
public class PricingController {

    private final PricingSettingsService pricingSettingsService;

    @GetMapping("/bottles")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public PricingDtos.BottlePricingSettingsResponse getBottlePricingSettings() {
        return pricingSettingsService.getBottlePricingSettings();
    }

    @PatchMapping("/bottles")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    public PricingDtos.BottlePricingSettingsResponse updateBottlePricingSettings(
            @Valid @RequestBody UpdateBottlePricingSettingsRequest request
    ) {
        return pricingSettingsService.updateBottlePricingSettings(request);
    }
}
