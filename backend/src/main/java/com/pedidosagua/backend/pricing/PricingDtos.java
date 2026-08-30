package com.pedidosagua.backend.pricing;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class PricingDtos {
    public record BottlePricingSettingsResponse(
            BigDecimal normalBottlePrice,
            BigDecimal preferentialBottlePrice
    ) {
    }

    public record UpdateBottlePricingSettingsRequest(
            @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal normalBottlePrice,
            @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal preferentialBottlePrice
    ) {
    }
}
