package com.rentalvisualba.prereservation.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CustomerPreReservationRequest(
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate,
    @NotEmpty List<@NotNull UUID> equipmentIds
) {}
