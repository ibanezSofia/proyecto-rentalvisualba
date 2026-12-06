package com.rentalvisualba.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "inventory_items")
public class InventoryItemView {
    @Id
    @Column(name = "item_key", nullable = false, length = 64)
    private String itemKey;
    @Column(name = "item_type", nullable = false, length = 20)
    private String itemType;
    @Column(name = "id", nullable = false)
    private UUID id;
    @Column(name = "code", nullable = false, length = 32)
    private String code;
    @Column(name = "name", nullable = false, length = 200)
    private String name;
    @Column(name = "category", nullable = false, length = 80)
    private String category;
    @Column(name = "daily_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyPrice;
    @Column(name = "location_zone_id")
    private UUID locationZoneId;
    @Column(name = "location_zone_name", length = 160)
    private String locationZoneName;
    @Enumerated(EnumType.STRING)
    @Column(name = "location_status", length = 30)
    private LocationStatus locationStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "technical_status", length = 40)
    private TechnicalStatus technicalStatus;
    @Column(name = "available", nullable = false)
    private boolean available;
    @Column(name = "editable", nullable = false)
    private boolean editable;
    @Column(name = "combined_state", nullable = false, length = 30)
    private String combinedState;
    @Column(name = "unavailable_reason")
    private String unavailableReason;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryItemView() {}

    public String getItemKey() { return itemKey; }
    public String getItemType() { return itemType; }
    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public BigDecimal getDailyPrice() { return dailyPrice; }
    public UUID getLocationZoneId() { return locationZoneId; }
    public String getLocationZoneName() { return locationZoneName; }
    public LocationStatus getLocationStatus() { return locationStatus; }
    public TechnicalStatus getTechnicalStatus() { return technicalStatus; }
    public boolean isAvailable() { return available; }
    public boolean isEditable() { return editable; }
    public String getCombinedState() { return combinedState; }
    public String getUnavailableReason() { return unavailableReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
