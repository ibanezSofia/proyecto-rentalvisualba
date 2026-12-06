package com.rentalvisualba.client.dto;

import com.rentalvisualba.client.entity.Client;
import java.time.Instant;
import java.util.UUID;

public record ClientManagementResponse(
    UUID id,
    String displayName,
    String email,
    String phone,
    String documentNumber,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
    public static ClientManagementResponse from(Client client) {
        return new ClientManagementResponse(
            client.getId(),
            client.getDisplayName(),
            client.getEmail(),
            client.getPhone(),
            client.getDocumentNumber(),
            client.isActive(),
            client.getCreatedAt(),
            client.getUpdatedAt()
        );
    }
}
