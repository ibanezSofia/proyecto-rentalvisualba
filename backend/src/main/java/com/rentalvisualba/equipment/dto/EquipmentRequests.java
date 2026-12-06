package com.rentalvisualba.equipment.dto;

import com.rentalvisualba.inventory.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public final class EquipmentRequests {
    private EquipmentRequests() {}
    public record Create(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal dailyPrice,
        @NotNull UUID locationZoneId) {}
    public record Update(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal dailyPrice,
        @NotNull UUID locationZoneId, @NotNull LocationStatus locationStatus,
        @NotNull TechnicalStatus technicalStatus, @NotNull Long version) {}
}
