package com.rentalvisualba.availability.dto;

import com.rentalvisualba.inventory.entity.InventoryItemType;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(
    LocalDate startDate,
    LocalDate endDate,
    List<ItemAvailability> items
) {
    public record ItemAvailability(
        UUID itemId,
        InventoryItemType itemType,
        String code,
        String name,
        boolean available,
        List<EquipmentIssue> issues
    ) {}

    public record EquipmentIssue(
        UUID itemId,
        String code,
        String name,
        List<String> reasons
    ) {}
}
