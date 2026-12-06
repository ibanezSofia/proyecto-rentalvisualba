package com.rentalvisualba.kit.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "kits")
public class Kit {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, updatable = false, length = 32)
    private String kitCode;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyPrice;
    @Version @Column(nullable = false)
    private long version;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    @OneToMany(mappedBy = "kit", cascade = CascadeType.ALL, orphanRemoval = true)
    private final Set<KitComponent> components = new LinkedHashSet<>();
    protected Kit() {}
    public Kit(String code, String name, BigDecimal price) { kitCode = code; this.name = name; dailyPrice = price; }
    @PrePersist void onCreate() { Instant now = Instant.now(); createdAt = now; updatedAt = now; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
    public UUID getId() { return id; } public String getKitCode() { return kitCode; } public String getName() { return name; }
    public BigDecimal getDailyPrice() { return dailyPrice; } public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
    public Set<KitComponent> getComponents() { return components; }
    public void setName(String v) { name = v; } public void setDailyPrice(BigDecimal v) { dailyPrice = v; }
    public void replaceComponents(Collection<KitComponent> values) { components.clear(); components.addAll(values); }
}
