package com.rentalvisualba.inventory.dto;
import com.rentalvisualba.inventory.entity.InventoryItemView;
import java.math.BigDecimal;
import java.util.UUID;
public record InventoryItemResponse(
    String itemType, UUID id, String code, String name, String category, BigDecimal dailyPrice,
    UUID locationZoneId, String locationZoneName, String locationStatus, String locationStatusLabel,
    String technicalStatus, String technicalStatusLabel, boolean available, boolean editable,
    String combinedState, String unavailableReason) {
    public static InventoryItemResponse from(InventoryItemView item) {
        return new InventoryItemResponse(
            item.getItemType(), item.getId(), item.getCode(), item.getName(), item.getCategory(), item.getDailyPrice(),
            item.getLocationZoneId(), item.getLocationZoneName(),
            item.getLocationStatus() == null ? null : item.getLocationStatus().name(),
            item.getLocationStatus() == null ? null : item.getLocationStatus().getLabel(),
            item.getTechnicalStatus() == null ? null : item.getTechnicalStatus().name(),
            item.getTechnicalStatus() == null ? null : item.getTechnicalStatus().getLabel(),
            item.isAvailable(), item.isEditable(), item.getCombinedState(), item.getUnavailableReason());
    }
}
