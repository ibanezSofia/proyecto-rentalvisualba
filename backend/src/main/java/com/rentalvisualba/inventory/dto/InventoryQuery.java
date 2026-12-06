package com.rentalvisualba.inventory.dto;

import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record InventoryQuery(
    String q,
    String itemType,
    String category,
    UUID locationZoneId,
    LocationStatus locationStatus,
    TechnicalStatus technicalStatus,
    Boolean available,
    String combinedState,
    BigDecimal minPrice,
    BigDecimal maxPrice
) {}
