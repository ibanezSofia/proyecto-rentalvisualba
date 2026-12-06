package com.rentalvisualba.employee.dto;

import com.rentalvisualba.employee.entity.EmployeeRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateEmployeeRequest(
    @NotBlank String displayName,
    @NotNull EmployeeRole role,
    @NotNull Boolean active
) {}
