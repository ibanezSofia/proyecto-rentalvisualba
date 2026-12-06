package com.rentalvisualba.rental.repository;

import java.util.UUID;

public interface EquipmentActivityProjection {
    UUID getEquipmentId();
    String getName();
    long getOperationCount();
}
