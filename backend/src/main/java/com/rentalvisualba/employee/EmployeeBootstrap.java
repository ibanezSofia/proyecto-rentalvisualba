package com.rentalvisualba.employee;

import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class EmployeeBootstrap {
    @Bean
    CommandLineRunner createConfiguredAdministrator(
        EmployeeRepository employees,
        PasswordEncoder passwordEncoder,
        @Value("${INITIAL_ADMIN_EMAIL:}") String email,
        @Value("${INITIAL_ADMIN_PASSWORD:}") String password,
        @Value("${INITIAL_ADMIN_NAME:Administrador}") String displayName
    ) {
        return args -> {
            if (email.isBlank() || password.isBlank()) return;
            String normalizedEmail = email.trim().toLowerCase();
            if (employees.findByEmailIgnoreCase(normalizedEmail).isPresent()) return;
            employees.save(new Employee(
                normalizedEmail,
                displayName.trim(),
                EmployeeRole.ADMINISTRADOR,
                passwordEncoder.encode(password)
            ));
        };
    }
}
