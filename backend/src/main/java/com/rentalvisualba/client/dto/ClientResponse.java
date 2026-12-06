package com.rentalvisualba.client.dto;

import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.entity.ClientRisk;
import java.time.Instant;
import java.util.UUID;

public record ClientResponse(
    UUID id,
    String displayName,
    String email,
    String phone,
    String documentNumber,
    ClientRisk risk,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {
    public static ClientResponse from(Client client) {
        return new ClientResponse(
            client.getId(), client.getDisplayName(), client.getEmail(), client.getPhone(),
            client.getDocumentNumber(), client.getRisk(), client.getNotes(),
            client.getCreatedAt(), client.getUpdatedAt()
        );
    }
}
