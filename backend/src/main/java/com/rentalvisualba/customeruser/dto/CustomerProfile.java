package com.rentalvisualba.customeruser.dto;

import com.rentalvisualba.customeruser.entity.CustomerUser;
import java.time.Instant;
import java.util.UUID;

public record CustomerProfile(
    UUID id,
    UUID clientId,
    String displayName,
    String email,
    Instant expiresAt
) {
    public static CustomerProfile from(CustomerUser user, Instant expiresAt) {
        return new CustomerProfile(
            user.getId(),
            user.getClient().getId(),
            user.getClient().getDisplayName(),
            user.getEmail(),
            expiresAt
        );
    }
}
