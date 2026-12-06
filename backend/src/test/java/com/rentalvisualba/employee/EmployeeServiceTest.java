package com.rentalvisualba.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.employee.dto.CreateEmployeeRequest;
import com.rentalvisualba.employee.dto.EmployeeResponse;
import com.rentalvisualba.employee.dto.UpdateEmployeeRequest;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.employee.service.EmployeeService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {
    private static final UUID ADMIN_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000011");

    @Mock
    private EmployeeRepository employees;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditEventService auditEvents;

    private EmployeeService service;
    private Employee administrator;

    @BeforeEach
    void setUp() {
        service = new EmployeeService(employees, passwordEncoder, auditEvents);
        administrator = employee("admin@rentalvisualba.com", "Administrador", EmployeeRole.ADMINISTRADOR, ADMIN_ID);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "admin@rentalvisualba.com",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))
            )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsEmployeesWithNormalizedEmailTrimmedNameAndAuditEvent() {
        when(employees.findByEmailIgnoreCase("nuevo@rentalvisualba.com")).thenReturn(Optional.empty());
        when(employees.findByEmailIgnoreCase("admin@rentalvisualba.com")).thenReturn(Optional.of(administrator));
        when(passwordEncoder.encode("temporal")).thenReturn("encoded-password");
        when(employees.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", EMPLOYEE_ID);
            return saved;
        });

        EmployeeResponse response = service.create(new CreateEmployeeRequest(
            "  Nuevo@RentalVisualBA.com  ",
            "  Nuevo Empleado  ",
            EmployeeRole.TECNICO,
            "temporal"
        ));

        assertEquals(EMPLOYEE_ID, response.id());
        assertEquals("nuevo@rentalvisualba.com", response.email());
        assertEquals("Nuevo Empleado", response.displayName());
        assertEquals(EmployeeRole.TECNICO, response.role());
        assertTrue(response.active());
        verify(passwordEncoder).encode("temporal");
        verify(auditEvents).record(ADMIN_ID, "EMPLOYEE_CREATED", "Employee", EMPLOYEE_ID);
    }

    @Test
    void rejectsDuplicateEmailsIgnoringCaseAndWhitespace() {
        when(employees.findByEmailIgnoreCase("nuevo@rentalvisualba.com")).thenReturn(Optional.of(administrator));

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> service.create(new CreateEmployeeRequest(
                "  NUEVO@rentalvisualba.com ",
                "Nuevo Empleado",
                EmployeeRole.RECEPCIONISTA,
                "temporal"
            ))
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(employees, never()).save(any(Employee.class));
        verifyNoInteractions(passwordEncoder, auditEvents);
    }

    @Test
    void rejectsTemporaryPasswordsShorterThanFiveCharacters() {
        when(employees.findByEmailIgnoreCase("nuevo@rentalvisualba.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> service.create(new CreateEmployeeRequest(
                "nuevo@rentalvisualba.com",
                "Nuevo Empleado",
                EmployeeRole.RECEPCIONISTA,
                "1234"
            ))
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(employees, never()).save(any(Employee.class));
        verifyNoInteractions(passwordEncoder, auditEvents);
    }

    @Test
    void updatesDisplayNameRoleAndActivationWithAnAuditEvent() {
        Employee existing = employee(
            "empleado@rentalvisualba.com",
            "Nombre Anterior",
            EmployeeRole.RECEPCIONISTA,
            EMPLOYEE_ID
        );
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.of(existing));
        when(employees.save(existing)).thenReturn(existing);
        when(employees.findByEmailIgnoreCase("admin@rentalvisualba.com")).thenReturn(Optional.of(administrator));

        EmployeeResponse response = service.update(
            EMPLOYEE_ID,
            new UpdateEmployeeRequest("  Nombre Actualizado  ", EmployeeRole.TECNICO, false)
        );

        assertEquals("Nombre Actualizado", response.displayName());
        assertEquals(EmployeeRole.TECNICO, response.role());
        assertFalse(response.active());
        verify(auditEvents).record(ADMIN_ID, "EMPLOYEE_UPDATED", "Employee", EMPLOYEE_ID);
    }

    @Test
    void rejectsUpdatesForUnknownEmployees() {
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> service.update(
                EMPLOYEE_ID,
                new UpdateEmployeeRequest("Nombre", EmployeeRole.RECEPCIONISTA, true)
            )
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(employees, never()).save(any(Employee.class));
        verifyNoInteractions(auditEvents);
    }

    @Test
    void listsEmployeesWithoutExposingPasswordData() {
        when(employees.findAll()).thenReturn(List.of(
            employee("empleado@rentalvisualba.com", "Empleado", EmployeeRole.RECEPCIONISTA, EMPLOYEE_ID)
        ));

        List<EmployeeResponse> result = service.list();

        assertEquals(1, result.size());
        assertEquals("empleado@rentalvisualba.com", result.get(0).email());
        assertEquals(EmployeeRole.RECEPCIONISTA, result.get(0).role());
    }

    private Employee employee(String email, String displayName, EmployeeRole role, UUID id) {
        Employee employee = new Employee(email, displayName, role, "encoded-password");
        ReflectionTestUtils.setField(employee, "id", id);
        return employee;
    }
}
