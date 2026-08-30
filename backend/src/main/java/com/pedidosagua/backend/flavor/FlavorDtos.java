package com.pedidosagua.backend.flavor;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public class FlavorDtos {

    public record CreateFlavorRequest(
            @NotBlank String name,
            @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal price,
            @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorHex,
            boolean seasonal
    ) {
    }

    public record UpdateFlavorRequest(
            @NotBlank String name,
            @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal price,
            @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorHex,
            boolean seasonal
    ) {
    }

    public record UpdateFlavorStatusRequest(boolean active) {
    }
}
