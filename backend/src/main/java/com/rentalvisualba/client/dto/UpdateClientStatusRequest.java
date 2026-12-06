package com.rentalvisualba.client.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateClientStatusRequest(@NotNull Boolean active) {}
