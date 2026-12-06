package com.rentalvisualba.employee.dto;

import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import java.time.Instant;
import java.util.UUID;

public record EmployeeResponse(
    UUID id,
    String email,
    String displayName,
    EmployeeRole role,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
            employee.getId(),
            employee.getEmail(),
            employee.getDisplayName(),
            employee.getRole(),
            employee.isActive(),
            employee.getCreatedAt(),
            employee.getUpdatedAt()
        );
    }
}
