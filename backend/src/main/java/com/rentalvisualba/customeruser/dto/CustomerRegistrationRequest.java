package com.rentalvisualba.customeruser.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRegistrationRequest(
    @NotBlank @Size(max = 200) String displayName,
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(max = 50) String phone,
    @NotBlank @Size(max = 100) String documentNumber,
    @NotBlank @Size(min = 12, max = 128) String password
) {}
