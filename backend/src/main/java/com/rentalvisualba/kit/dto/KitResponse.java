package com.rentalvisualba.kit.dto;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.kit.entity.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public record KitResponse(UUID id, String kitCode, String name, BigDecimal dailyPrice, List<Component> components, boolean available, boolean editable, long version, Instant createdAt, Instant updatedAt) {
    public record Component(UUID equipmentId, String equipmentCode, String name) {}
    public static KitResponse from(Kit k, Set<UUID> activeRentedEquipmentIds) {
        List<Component> components = k.getComponents().stream().map(c -> new Component(c.getEquipment().getId(), c.getEquipment().getEquipmentCode(), c.getEquipment().getName())).toList();
        boolean rented = k.getComponents().stream()
            .anyMatch(c -> activeRentedEquipmentIds.contains(c.getEquipment().getId())
                || c.getEquipment().getLocationStatus() == LocationStatus.RENTED);
        boolean available = !components.isEmpty() && !rented && k.getComponents().stream().allMatch(c ->
            c.getEquipment().getLocationStatus() == LocationStatus.IN_DEPOT
                && c.getEquipment().getTechnicalStatus() == TechnicalStatus.OPTIMAL);
        return new KitResponse(k.getId(), k.getKitCode(), k.getName(), k.getDailyPrice(), components, available, !rented, k.getVersion(), k.getCreatedAt(), k.getUpdatedAt());
    }
}
