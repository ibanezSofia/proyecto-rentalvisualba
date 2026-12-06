package com.rentalvisualba.location.dto;
import com.rentalvisualba.location.entity.LocationZone;
import java.util.UUID;
public record LocationZoneDto(UUID id, String name, boolean active) {
    public static LocationZoneDto from(LocationZone z) { return new LocationZoneDto(z.getId(), z.getName(), z.isActive()); }
}
