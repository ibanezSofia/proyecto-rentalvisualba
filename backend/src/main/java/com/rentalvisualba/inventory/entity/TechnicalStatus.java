package com.rentalvisualba.inventory.entity;

public enum TechnicalStatus {
    OPTIMAL("Óptimo"),
    IN_REPAIR("En Reparación"),
    UNDER_TECHNICAL_REVIEW("En Revisión Técnica");

    private final String label;
    TechnicalStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
