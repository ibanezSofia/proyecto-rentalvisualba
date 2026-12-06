package com.rentalvisualba.equipment.dto;

import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CatalogEquipmentResponse(
    UUID id,
    String code,
    String name,
    String category,
    BigDecimal dailyPrice,
    String locationZoneName,
    LocationStatus locationStatus,
    TechnicalStatus technicalStatus,
    boolean available,
    List<String> availabilityReasons,
    LocalDate startDate,
    LocalDate endDate
) {
    public static CatalogEquipmentResponse from(
        Equipment equipment,
        boolean available,
        List<String> availabilityReasons,
        LocalDate startDate,
        LocalDate endDate
    ) {
        return new CatalogEquipmentResponse(
            equipment.getId(),
            equipment.getEquipmentCode(),
            equipment.getName(),
            equipment.getCategory(),
            equipment.getDailyPrice(),
            equipment.getLocationZone().getName(),
            equipment.getLocationStatus(),
            equipment.getTechnicalStatus(),
            available,
            availabilityReasons,
            startDate,
            endDate
        );
    }
}
