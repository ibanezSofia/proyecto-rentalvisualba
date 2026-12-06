package com.rentalvisualba.employee.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.employee.dto.CreateEmployeeRequest;
import com.rentalvisualba.employee.dto.EmployeeResponse;
import com.rentalvisualba.employee.dto.UpdateEmployeeRequest;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class EmployeeService {
    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService auditEvents;

    public EmployeeService(EmployeeRepository employees, PasswordEncoder passwordEncoder, AuditEventService auditEvents) {
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.auditEvents = auditEvents;
    }

    public List<EmployeeResponse> list() {
        return employees.findAll().stream().map(EmployeeResponse::from).toList();
    }

    public EmployeeResponse create(CreateEmployeeRequest request) {
        String email = normalizeEmail(request.email());
        if (employees.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un empleado con ese email.");
        }
        if (request.temporaryPassword().length() < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 5 caracteres.");
        }
        Employee employee = new Employee(
            email,
            request.displayName().trim(),
            request.role(),
            passwordEncoder.encode(request.temporaryPassword())
        );
        Employee saved = employees.save(employee);
        auditEvents.record(currentActorId(), "EMPLOYEE_CREATED", "Employee", saved.getId());
        return EmployeeResponse.from(saved);
    }

    public EmployeeResponse update(UUID id, UpdateEmployeeRequest request) {
        Employee employee = employees.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado no encontrado."));
        employee.setDisplayName(request.displayName().trim());
        employee.setRole(request.role());
        employee.setActive(request.active());
        Employee saved = employees.save(employee);
        auditEvents.record(currentActorId(), "EMPLOYEE_UPDATED", "Employee", saved.getId());
        return EmployeeResponse.from(saved);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private UUID currentActorId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return employees.findByEmailIgnoreCase(email)
            .map(Employee::getId)
            .orElseThrow(() -> new IllegalStateException("No se pudo identificar al administrador actuante."));
    }
}
