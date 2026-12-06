package com.rentalvisualba.rental.dto;

import com.rentalvisualba.rental.entity.RentalStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RentalResponse(
    UUID id,
    String clientName,
    LocalDate startDate,
    LocalDate endDate,
    BigDecimal totalAmount,
    BigDecimal lateFeeAmount,
    RentalStatus status,
    boolean overdue,
    long overdueDays,
    List<EquipmentSummary> equipment
) {
    public record EquipmentSummary(UUID id, String code, String name) {}
}
