package com.rentalvisualba.inventory.entity;

public enum LocationStatus {
    IN_DEPOT("En Depósito"),
    RENTED("Alquilado"),
    IN_WORKSHOP("En Taller");

    private final String label;
    LocationStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
