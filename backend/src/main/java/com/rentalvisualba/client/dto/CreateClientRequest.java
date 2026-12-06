package com.rentalvisualba.client.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateClientRequest(
    @NotBlank @Size(max = 200) String displayName,
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(max = 50) String phone,
    @NotBlank @Size(max = 100) String documentNumber,
    String notes
) {}
