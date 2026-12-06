package com.rentalvisualba.equipment.dto;

import com.rentalvisualba.equipment.entity.Equipment;
import java.time.Instant;
import java.util.UUID;

public record EquipmentResponse(
    UUID id, String equipmentCode, String name, String category, java.math.BigDecimal dailyPrice,
    UUID locationZoneId, String locationZoneName, String locationStatus, String locationStatusLabel,
    String technicalStatus, String technicalStatusLabel, boolean editable, long version,
    Instant createdAt, Instant updatedAt) {
    public static EquipmentResponse from(Equipment e) {
        return new EquipmentResponse(e.getId(), e.getEquipmentCode(), e.getName(), e.getCategory(), e.getDailyPrice(),
            e.getLocationZone().getId(), e.getLocationZone().getName(), e.getLocationStatus().name(), e.getLocationStatus().getLabel(),
            e.getTechnicalStatus().name(), e.getTechnicalStatus().getLabel(), e.getLocationStatus() != com.rentalvisualba.inventory.entity.LocationStatus.RENTED,
            e.getVersion(), e.getCreatedAt(), e.getUpdatedAt());
    }
}
