package com.rentalvisualba.equipment.dto;

import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import java.util.UUID;

public record EquipmentQuery(
    String q,
    String category,
    UUID locationZoneId,
    LocationStatus locationStatus,
    TechnicalStatus technicalStatus,
    Boolean available
) {}
