package com.rentalvisualba.employee;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.employee.controller.EmployeeController;
import com.rentalvisualba.employee.dto.EmployeeResponse;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.employee.service.EmployeeService;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(EmployeeController.class)
@Import({SecurityConfig.class, SessionAuthenticationFilter.class})
class EmployeeApiContractTest {
    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmployeeService employeeService;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    private EmployeeResponse response;

    @BeforeEach
    void setUp() {
        response = new EmployeeResponse(
            EMPLOYEE_ID,
            "empleado@rentalvisualba.com",
            "Empleado de Prueba",
            EmployeeRole.RECEPCIONISTA,
            true,
            Instant.parse("2026-01-01T10:00:00Z"),
            Instant.parse("2026-01-02T10:00:00Z")
        );
    }

    @Test
    void rejectsRequestsWithoutAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsReceptionistsFromListingEmployees() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isForbidden());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "TECNICO")
    void rejectsTechniciansFromListingEmployees() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isForbidden());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void returnsSafeEmployeeDataForAdministrators() throws Exception {
        when(employeeService.list()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(EMPLOYEE_ID.toString()))
            .andExpect(jsonPath("$[0].email").value("empleado@rentalvisualba.com"))
            .andExpect(jsonPath("$[0].displayName").value("Empleado de Prueba"))
            .andExpect(jsonPath("$[0].role").value("RECEPCIONISTA"))
            .andExpect(jsonPath("$[0].active").value(true))
            .andExpect(jsonPath("$[0].passwordHash").doesNotExist());

        verify(employeeService).list();
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void createsEmployeesWithTheSafeResponseContract() throws Exception {
        when(employeeService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/employees")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "displayName": "Empleado de Prueba",
                      "role": "RECEPCIONISTA",
                      "temporaryPassword": "temporal"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(EMPLOYEE_ID.toString()))
            .andExpect(jsonPath("$.email").value("empleado@rentalvisualba.com"))
            .andExpect(jsonPath("$.role").value("RECEPCIONISTA"))
            .andExpect(jsonPath("$.active").value(true))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andExpect(jsonPath("$.temporaryPassword").doesNotExist());

        verify(employeeService).create(any());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsReceptionistsFromCreatingEmployees() throws Exception {
        mockMvc.perform(post("/api/v1/employees")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "displayName": "Empleado de Prueba",
                      "role": "RECEPCIONISTA",
                      "temporaryPassword": "temporal"
                    }
                    """))
            .andExpect(status().isForbidden());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void rejectsRolesOutsideTheFixedEnum() throws Exception {
        mockMvc.perform(post("/api/v1/employees")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "displayName": "Empleado de Prueba",
                      "role": "SUPERVISOR",
                      "temporaryPassword": "temporal"
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void returnsConflictWhenTheEmailAlreadyExists() throws Exception {
        when(employeeService.create(any()))
            .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un empleado con ese email."));

        mockMvc.perform(post("/api/v1/employees")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "displayName": "Empleado de Prueba",
                      "role": "RECEPCIONISTA",
                      "temporaryPassword": "temporal"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("Ya existe un empleado con ese email."));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void updatesEmployeeActivationAndRoleForAdministrators() throws Exception {
        EmployeeResponse updated = new EmployeeResponse(
            EMPLOYEE_ID,
            "empleado@rentalvisualba.com",
            "Empleado Actualizado",
            EmployeeRole.TECNICO,
            false,
            Instant.parse("2026-01-01T10:00:00Z"),
            Instant.parse("2026-01-03T10:00:00Z")
        );
        when(employeeService.update(any(), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/employees/{id}", EMPLOYEE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayName": "Empleado Actualizado",
                      "role": "TECNICO",
                      "active": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.displayName").value("Empleado Actualizado"))
            .andExpect(jsonPath("$.role").value("TECNICO"))
            .andExpect(jsonPath("$.active").value(false));

        verify(employeeService).update(any(), any());
    }
}
