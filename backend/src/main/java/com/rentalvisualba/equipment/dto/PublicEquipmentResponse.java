package com.rentalvisualba.equipment.dto;

import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record PublicEquipmentResponse(
    UUID id,
    String code,
    String name,
    String category,
    BigDecimal dailyPrice,
    String locationZoneName,
    LocationStatus locationStatus,
    TechnicalStatus technicalStatus
) {
    public static PublicEquipmentResponse from(Equipment equipment) {
        return new PublicEquipmentResponse(
            equipment.getId(),
            equipment.getEquipmentCode(),
            equipment.getName(),
            equipment.getCategory(),
            equipment.getDailyPrice(),
            equipment.getLocationZone().getName(),
            equipment.getLocationStatus(),
            equipment.getTechnicalStatus()
        );
    }
}
