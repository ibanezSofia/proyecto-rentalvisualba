package com.rentalvisualba.employee.repository;

import com.rentalvisualba.employee.entity.Employee;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    Optional<Employee> findByEmailIgnoreCase(String email);
}
