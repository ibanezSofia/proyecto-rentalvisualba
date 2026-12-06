package com.rentalvisualba.availability.dto;

import com.rentalvisualba.inventory.entity.InventoryItemType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AvailabilityRequest(
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate,
    @NotEmpty List<@NotNull @Valid Item> items
) {
    public record Item(
        @NotNull InventoryItemType itemType,
        @NotNull UUID itemId
    ) {}
}
