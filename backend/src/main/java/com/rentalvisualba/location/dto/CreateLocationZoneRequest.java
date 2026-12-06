package com.rentalvisualba.location.dto;
import jakarta.validation.constraints.NotBlank;
public record CreateLocationZoneRequest(@NotBlank String name) {}
