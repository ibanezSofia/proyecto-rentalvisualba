package com.rentalvisualba.prereservation.entity;

import com.rentalvisualba.client.entity.Client;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pre_reservations")
public class PreReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PreReservationStatus status;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "preReservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PreReservationItem> items = new ArrayList<>();

    protected PreReservation() {}

    public PreReservation(
        Client client,
        PreReservationStatus status,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalAmount
    ) {
        this.client = client;
        this.status = status;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalAmount = totalAmount;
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

    public void updateDetails(
        Client client,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalAmount
    ) {
        this.client = client;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalAmount = totalAmount;
    }

    public void replaceItems(List<PreReservationItem> replacement) {
        items.clear();
        items.addAll(replacement);
    }

    public void decide(PreReservationStatus status) {
        this.status = status;
    }

    public UUID getId() { return id; }
    public Client getClient() { return client; }
    public PreReservationStatus getStatus() { return status; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<PreReservationItem> getItems() { return items; }
}
