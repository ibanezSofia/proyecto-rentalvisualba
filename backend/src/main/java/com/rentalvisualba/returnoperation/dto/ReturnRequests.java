package com.rentalvisualba.returnoperation.dto;

import jakarta.validation.constraints.NotNull;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.inventory.entity.LocationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class ReturnRequests {
    private ReturnRequests() {
    }

    public record CheckIn(
            @NotNull Boolean received,
            Boolean functioning,
            Boolean accessoriesComplete,
            Boolean newPhysicalDamage,
            LocationStatus destinationStatus,
            TechnicalStatus technicalStatus,
            UUID locationZoneId,
            @Size(max = 1000) String observations) {
    }
}
