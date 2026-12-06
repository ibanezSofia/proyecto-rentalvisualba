package com.rentalvisualba.equipment.entity;

import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.location.entity.LocationZone;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "equipment")
public class Equipment {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, updatable = false, length = 32)
    private String equipmentCode;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyPrice;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_zone_id", nullable = false)
    private LocationZone locationZone;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private LocationStatus locationStatus;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    private TechnicalStatus technicalStatus;
    @Version @Column(nullable = false)
    private long version;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;

    protected Equipment() {}
    public Equipment(String code, String name, String category, BigDecimal price, LocationZone zone) {
        this.equipmentCode = code; this.name = name; this.category = category; this.dailyPrice = price;
        this.locationZone = zone; this.locationStatus = LocationStatus.IN_DEPOT; this.technicalStatus = TechnicalStatus.OPTIMAL;
    }
    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; } public String getEquipmentCode() { return equipmentCode; }
    public String getName() { return name; } public String getCategory() { return category; }
    public BigDecimal getDailyPrice() { return dailyPrice; } public LocationZone getLocationZone() { return locationZone; }
    public LocationStatus getLocationStatus() { return locationStatus; } public TechnicalStatus getTechnicalStatus() { return technicalStatus; }
    public long getVersion() { return version; } public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
    public void setName(String v) { name = v; } public void setCategory(String v) { category = v; }
    public void setDailyPrice(BigDecimal v) { dailyPrice = v; } public void setLocationZone(LocationZone v) { locationZone = v; }
    public void setLocationStatus(LocationStatus v) { locationStatus = v; } public void setTechnicalStatus(TechnicalStatus v) { technicalStatus = v; }
}
