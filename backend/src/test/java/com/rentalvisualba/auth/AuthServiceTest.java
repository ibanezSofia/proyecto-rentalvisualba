package com.rentalvisualba.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.rentalvisualba.auth.dto.EmployeeProfile;
import com.rentalvisualba.auth.service.AuthService;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private EmployeeRepository employees;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        service = new AuthService(employees, passwordEncoder);
        employee = new Employee(
            "empleado@rentalvisualba.com",
            "Empleado de Prueba",
            EmployeeRole.RECEPCIONISTA,
            "encoded-password"
        );
    }

    @Test
    void authenticatesUsingANormalizedEmailAndTheStoredPasswordHash() {
        when(employees.findByEmailIgnoreCase("empleado@rentalvisualba.com"))
            .thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("secret", "encoded-password")).thenReturn(true);

        Employee authenticated = service.authenticate("  Empleado@RentalVisualBA.com  ", "secret");

        assertSame(employee, authenticated);
        assertEquals("encoded-password", authenticated.getPasswordHash());
        verify(employees).findByEmailIgnoreCase("empleado@rentalvisualba.com");
        verify(passwordEncoder).matches("secret", "encoded-password");
    }

    @Test
    void returnsTheFixedRoleInTheAuthenticatedProfile() {
        when(employees.findByEmailIgnoreCase("empleado@rentalvisualba.com"))
            .thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("secret", "encoded-password")).thenReturn(true);

        EmployeeProfile profile = EmployeeProfile.from(service.authenticate("empleado@rentalvisualba.com", "secret"));

        assertEquals(EmployeeRole.RECEPCIONISTA, profile.role());
        assertEquals("empleado@rentalvisualba.com", profile.email());
    }

    @Test
    void rejectsAnUnknownEmailWithTheGenericError() {
        when(employees.findByEmailIgnoreCase("desconocido@rentalvisualba.com"))
            .thenReturn(Optional.empty());

        BadCredentialsException error = assertThrows(
            BadCredentialsException.class,
            () -> service.authenticate("desconocido@rentalvisualba.com", "secret")
        );

        assertEquals("Invalid credentials", error.getMessage());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void rejectsAnInactiveEmployeeEvenWhenThePasswordMatches() {
        employee.setActive(false);
        when(employees.findByEmailIgnoreCase("empleado@rentalvisualba.com"))
            .thenReturn(Optional.of(employee));

        BadCredentialsException error = assertThrows(
            BadCredentialsException.class,
            () -> service.authenticate("empleado@rentalvisualba.com", "secret")
        );

        assertEquals("Invalid credentials", error.getMessage());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void rejectsAnIncorrectPasswordWithTheGenericError() {
        when(employees.findByEmailIgnoreCase("empleado@rentalvisualba.com"))
            .thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("incorrecta", "encoded-password")).thenReturn(false);

        BadCredentialsException error = assertThrows(
            BadCredentialsException.class,
            () -> service.authenticate("empleado@rentalvisualba.com", "incorrecta")
        );

        assertEquals("Invalid credentials", error.getMessage());
        verify(passwordEncoder).matches("incorrecta", "encoded-password");
    }
}
