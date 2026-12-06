package com.rentalvisualba.kit.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
public final class KitRequests {
    private KitRequests() {}
    public record Create(@NotBlank @Size(max = 200) String name, @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal dailyPrice, @NotEmpty List<UUID> componentEquipmentIds) {}
    public record Update(@NotBlank @Size(max = 200) String name, @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal dailyPrice, @NotEmpty List<UUID> componentEquipmentIds, @NotNull Long version) {}
}
