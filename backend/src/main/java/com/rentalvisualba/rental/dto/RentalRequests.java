package com.rentalvisualba.rental.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RentalRequests {
    private RentalRequests() {}

    public record Create(
        @NotNull UUID clientId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotEmpty List<@NotNull UUID> equipmentIds
    ) {}
}
