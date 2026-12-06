package com.rentalvisualba.auth;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.auth.controller.AuthController;
import com.rentalvisualba.auth.service.AuthService;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, SessionAuthenticationFilter.class})
class AuthApiContractTest {
    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee(
            "empleado@rentalvisualba.com",
            "Empleado de Prueba",
            EmployeeRole.RECEPCIONISTA,
            "encoded-password"
        );
        ReflectionTestUtils.setField(employee, "id", EMPLOYEE_ID);
    }

    @Test
    void loginReturnsTheAuthenticatedProfileAndCreatesTheSession() throws Exception {
        when(authService.authenticate("empleado@rentalvisualba.com", "secret")).thenReturn(employee);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "password": "secret"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employee.id").value(EMPLOYEE_ID.toString()))
            .andExpect(jsonPath("$.employee.displayName").value("Empleado de Prueba"))
            .andExpect(jsonPath("$.employee.email").value("empleado@rentalvisualba.com"))
            .andExpect(jsonPath("$.employee.role").value("RECEPCIONISTA"))
            .andExpect(jsonPath("$.employee.passwordHash").doesNotExist())
            .andExpect(jsonPath("$.expiresAt").exists())
            .andReturn();

        assertSame(
            EMPLOYEE_ID,
            result.getRequest().getSession(false).getAttribute("authenticatedEmployee")
        );
    }

    @Test
    void loginReturnsTheGenericInvalidCredentialsError() throws Exception {
        when(authService.authenticate("desconocido@rentalvisualba.com", "secret"))
            .thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "desconocido@rentalvisualba.com",
                      "password": "secret"
                    }
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Credenciales inválidas o cuenta inactiva."));
    }

    @Test
    void logoutInvalidatesTheCurrentSession() throws Exception {
        MockHttpSession session = sessionWithEmployee();

        mockMvc.perform(post("/api/v1/auth/logout").session(session).with(csrf()))
            .andExpect(status().isNoContent());

        assertTrue(session.isInvalid());
    }

    @Test
    void meReturnsTheAuthenticatedProfileForAnActiveEmployee() throws Exception {
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));

        mockMvc.perform(get("/api/v1/auth/me").session(sessionWithEmployee()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(EMPLOYEE_ID.toString()))
            .andExpect(jsonPath("$.displayName").value("Empleado de Prueba"))
            .andExpect(jsonPath("$.email").value("empleado@rentalvisualba.com"))
            .andExpect(jsonPath("$.role").value("RECEPCIONISTA"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void meRejectsRequestsWithoutASession() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(employees);
    }

    @Test
    void meRejectsAnInactiveEmployeeAndInvalidatesTheSession() throws Exception {
        employee.setActive(false);
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
        MockHttpSession session = sessionWithEmployee();

        mockMvc.perform(get("/api/v1/auth/me").session(session))
            .andExpect(status().isUnauthorized());

        assertTrue(session.isInvalid());
    }

    private MockHttpSession sessionWithEmployee() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("authenticatedEmployee", EMPLOYEE_ID);
        return session;
    }
}
