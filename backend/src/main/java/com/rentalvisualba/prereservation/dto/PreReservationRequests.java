package com.rentalvisualba.prereservation.dto;

import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PreReservationRequests {
    private PreReservationRequests() {}

    public record Create(
        @NotNull UUID clientId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @DecimalMin("0.00") BigDecimal totalAmount,
        @NotEmpty List<@NotNull UUID> equipmentIds
    ) {}

    public record Update(
        @NotNull UUID clientId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @DecimalMin("0.00") BigDecimal totalAmount,
        @NotEmpty List<@NotNull UUID> equipmentIds
    ) {}

    public record Decision(@NotNull PreReservationStatus status) {}
}
