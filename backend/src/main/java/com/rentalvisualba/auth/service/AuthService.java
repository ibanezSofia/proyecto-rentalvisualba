package com.rentalvisualba.auth.service;

import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;

    public AuthService(EmployeeRepository employees, PasswordEncoder passwordEncoder) {
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
    }

    public Employee authenticate(String email, String password) {
        Employee employee = employees.findByEmailIgnoreCase(email.trim().toLowerCase())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!employee.isActive() || !passwordEncoder.matches(password, employee.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return employee;
    }
}
