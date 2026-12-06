package com.rentalvisualba.returnoperation.entity;

import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.location.entity.LocationZone;
import com.rentalvisualba.rental.entity.RentalItem;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "return_operations")
public class ReturnOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_item_id", nullable = false)
    private RentalItem rentalItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(nullable = false)
    private UUID performedBy;

    @Column(nullable = false)
    private boolean received;

    @Column
    private Boolean functioning;

    @Column
    private Boolean accessoriesComplete;

    @Column
    private Boolean newPhysicalDamage;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private LocationStatus destinationStatus;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private TechnicalStatus technicalStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_zone_id")
    private LocationZone destinationZone;

    @Column(length = 1000)
    private String observations;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ReturnOperation() {
    }

    public ReturnOperation(
            RentalItem rentalItem,
            Equipment equipment,
            UUID performedBy,
            boolean received,
            Boolean functioning,
            Boolean accessoriesComplete,
            Boolean newPhysicalDamage,
            LocationStatus destinationStatus,
            TechnicalStatus technicalStatus,
            LocationZone destinationZone,
            String observations,
            Instant recordedAt) {
        this.rentalItem = rentalItem;
        this.equipment = equipment;
        this.performedBy = performedBy;
        this.received = received;
        this.functioning = functioning;
        this.accessoriesComplete = accessoriesComplete;
        this.newPhysicalDamage = newPhysicalDamage;
        this.destinationStatus = destinationStatus;
        this.technicalStatus = technicalStatus;
        this.destinationZone = destinationZone;
        this.observations = observations;
        this.recordedAt = recordedAt;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public RentalItem getRentalItem() {
        return rentalItem;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public UUID getPerformedBy() {
        return performedBy;
    }

    public boolean isReceived() {
        return received;
    }

    public Boolean isFunctioning() {
        return functioning;
    }

    public Boolean isAccessoriesComplete() {
        return accessoriesComplete;
    }

    public Boolean isNewPhysicalDamage() {
        return newPhysicalDamage;
    }

    public LocationStatus getDestinationStatus() {
        return destinationStatus;
    }

    public TechnicalStatus getTechnicalStatus() {
        return technicalStatus;
    }

    public LocationZone getDestinationZone() {
        return destinationZone;
    }

    public String getObservations() {
        return observations;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
