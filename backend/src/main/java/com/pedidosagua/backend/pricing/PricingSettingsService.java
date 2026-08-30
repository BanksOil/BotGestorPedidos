package com.pedidosagua.backend.pricing;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PricingSettingsService {

    private final PricingSettingsRepository pricingSettingsRepository;

    public PricingDtos.BottlePricingSettingsResponse getBottlePricingSettings() {
        PricingSettings settings = getEntity();
        return new PricingDtos.BottlePricingSettingsResponse(
                settings.getNormalBottlePrice(),
                settings.getPreferentialBottlePrice()
        );
    }

    public PricingDtos.BottlePricingSettingsResponse updateBottlePricingSettings(
            PricingDtos.UpdateBottlePricingSettingsRequest request
    ) {
        PricingSettings settings = getEntity();
        settings.setNormalBottlePrice(request.normalBottlePrice());
        settings.setPreferentialBottlePrice(request.preferentialBottlePrice());
        PricingSettings saved = pricingSettingsRepository.save(settings);
        return new PricingDtos.BottlePricingSettingsResponse(
                saved.getNormalBottlePrice(),
                saved.getPreferentialBottlePrice()
        );
    }

    public BigDecimal resolveBottlePrice(boolean preferentialPricing, BigDecimal fallbackPrice) {
        PricingSettings settings = getEntity();
        if (preferentialPricing) {
            if (settings.getPreferentialBottlePrice() != null) {
                return settings.getPreferentialBottlePrice();
            }
            if (settings.getNormalBottlePrice() != null) {
                return settings.getNormalBottlePrice();
            }
        } else if (settings.getNormalBottlePrice() != null) {
            return settings.getNormalBottlePrice();
        }

        return fallbackPrice == null ? BigDecimal.ZERO : fallbackPrice;
    }

    public PricingSettings getEntity() {
        return pricingSettingsRepository.findById(PricingSettings.SINGLETON_ID)
                .orElseGet(() -> pricingSettingsRepository.save(PricingSettings.builder()
                        .id(PricingSettings.SINGLETON_ID)
                        .build()));
    }
}
