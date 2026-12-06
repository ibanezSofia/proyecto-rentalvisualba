package com.rentalvisualba.auth.controller;

import com.rentalvisualba.auth.dto.EmployeeProfile;
import com.rentalvisualba.auth.dto.LoginRequest;
import com.rentalvisualba.auth.dto.LoginResponse;
import com.rentalvisualba.auth.service.AuthService;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String EMPLOYEE_SESSION_KEY = "authenticatedEmployee";
    private final AuthService authService;
    private final EmployeeRepository employeeRepository;

    public AuthController(AuthService authService, EmployeeRepository employeeRepository) {
        this.authService = authService;
        this.employeeRepository = employeeRepository;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        Employee employee = authService.authenticate(request.email(), request.password());
        servletRequest.getSession(true).setAttribute(EMPLOYEE_SESSION_KEY, employee.getId());
        return new LoginResponse(EmployeeProfile.from(employee), Instant.now().plusSeconds(3600));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @GetMapping("/me")
    public ResponseEntity<EmployeeProfile> me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(EMPLOYEE_SESSION_KEY) == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Object employeeId = session.getAttribute(EMPLOYEE_SESSION_KEY);
        if (!(employeeId instanceof java.util.UUID id)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return employeeRepository.findById(id)
            .filter(Employee::isActive)
            .map(employee -> ResponseEntity.ok(EmployeeProfile.from(employee)))
            .orElseGet(() -> {
                session.invalidate();
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            });
    }
}
