package com.rentalvisualba.rental.entity;

import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.prereservation.entity.PreReservation;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "rentals")
public class Rental {
    public static final BigDecimal DEFAULT_LATE_FEE_RATE_PERCENT = new BigDecimal("20.00");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pre_reservation_id", unique = true)
    private PreReservation preReservation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RentalStatus status;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal lateFeeRatePercent = DEFAULT_LATE_FEE_RATE_PERCENT;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal lateFeeAmount = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "rental", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<RentalItem> items = new ArrayList<>();

    protected Rental() {}

    public Rental(
        Client client,
        PreReservation preReservation,
        RentalStatus status,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalAmount
    ) {
        this.client = client;
        this.preReservation = preReservation;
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

    public UUID getId() { return id; }
    public Client getClient() { return client; }
    public PreReservation getPreReservation() { return preReservation; }
    public RentalStatus getStatus() { return status; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public BigDecimal getLateFeeRatePercent() { return lateFeeRatePercent; }
    public BigDecimal getLateFeeAmount() { return lateFeeAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<RentalItem> getItems() { return items; }
    public void addItem(RentalItem item) { items.add(item); }
    public void markOverdue() {
        if (status == RentalStatus.ACTIVE) {
            status = RentalStatus.EN_MORA;
        }
    }
    public void assessLateFee(BigDecimal amount) {
        lateFeeAmount = amount.setScale(2, RoundingMode.HALF_UP);
    }
    public void complete() { status = RentalStatus.COMPLETED; }
}
