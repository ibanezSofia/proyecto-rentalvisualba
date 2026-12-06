package com.rentalvisualba.prereservation.entity;

import com.rentalvisualba.equipment.entity.Equipment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pre_reservation_items", uniqueConstraints = {
    @UniqueConstraint(
        name = "uk_pre_reservation_items_reservation_equipment",
        columnNames = {"pre_reservation_id", "equipment_id"}
    )
})
public class PreReservationItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pre_reservation_id", nullable = false)
    private PreReservation preReservation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyPrice;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected PreReservationItem() {}

    public PreReservationItem(
        PreReservation preReservation,
        Equipment equipment,
        BigDecimal dailyPrice
    ) {
        this.preReservation = preReservation;
        this.equipment = equipment;
        this.dailyPrice = dailyPrice;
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

    public void updateDailyPrice(BigDecimal dailyPrice) {
        this.dailyPrice = dailyPrice;
    }

    public UUID getId() { return id; }
    public PreReservation getPreReservation() { return preReservation; }
    public Equipment getEquipment() { return equipment; }
    public BigDecimal getDailyPrice() { return dailyPrice; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
