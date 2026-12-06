package com.rentalvisualba.employee.dto;

import com.rentalvisualba.employee.entity.EmployeeRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateEmployeeRequest(
    @NotBlank @Email String email,
    @NotBlank String displayName,
    @NotNull EmployeeRole role,
    @NotBlank String temporaryPassword
) {}
