package com.rentalvisualba.auth.dto;

import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import java.util.UUID;

public record EmployeeProfile(UUID id, String displayName, String email, EmployeeRole role) {
    public static EmployeeProfile from(Employee employee) {
        return new EmployeeProfile(employee.getId(), employee.getDisplayName(), employee.getEmail(), employee.getRole());
    }
}
