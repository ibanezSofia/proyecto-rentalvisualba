package com.rentalvisualba.rental.entity;

import com.rentalvisualba.equipment.entity.Equipment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rental_items", uniqueConstraints = {
    @UniqueConstraint(name = "uk_rental_items_rental_equipment", columnNames = {"rental_id", "equipment_id"})
})
public class RentalItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_id", nullable = false)
    private Rental rental;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyPrice;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected RentalItem() {}

    public RentalItem(Rental rental, Equipment equipment, BigDecimal dailyPrice) {
        this.rental = rental;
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

    public UUID getId() { return id; }
    public Rental getRental() { return rental; }
    public Equipment getEquipment() { return equipment; }
    public BigDecimal getDailyPrice() { return dailyPrice; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
