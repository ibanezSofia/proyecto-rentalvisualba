package com.rentalvisualba.dashboard.dto;

import java.util.UUID;

public record EquipmentActivityResponse(
    UUID equipmentId,
    String name,
    long operationCount,
    int relativePercent
) {}
