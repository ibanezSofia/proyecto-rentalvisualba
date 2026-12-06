package com.rentalvisualba.prereservation.dto;

import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PreReservationResponse(
    UUID id,
    UUID clientId,
    String clientName,
    String contact,
    LocalDate startDate,
    LocalDate endDate,
    BigDecimal totalAmount,
    PreReservationStatus status,
    String availability,
    UUID rentalId,
    List<EquipmentSummary> equipment,
    Instant createdAt,
    Instant updatedAt
) {
    public record EquipmentSummary(UUID id, String code, String name) {}
}
