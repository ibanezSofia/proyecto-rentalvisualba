package com.rentalvisualba.employee.controller;

import com.rentalvisualba.employee.dto.CreateEmployeeRequest;
import com.rentalvisualba.employee.dto.EmployeeResponse;
import com.rentalvisualba.employee.dto.UpdateEmployeeRequest;
import com.rentalvisualba.employee.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employees")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public List<EmployeeResponse> list() {
        return employeeService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody CreateEmployeeRequest request) {
        return employeeService.create(request);
    }

    @PatchMapping("/{id}")
    public EmployeeResponse update(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateEmployeeRequest request
    ) {
        return employeeService.update(id, request);
    }
}
