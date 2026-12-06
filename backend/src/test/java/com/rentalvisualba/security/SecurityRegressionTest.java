package com.rentalvisualba.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.auth.controller.AuthController;
import com.rentalvisualba.auth.service.AuthService;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.entity.EmployeeRole;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.equipment.controller.EquipmentController;
import com.rentalvisualba.equipment.service.EquipmentService;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({AuthController.class, EquipmentController.class})
@Import({SecurityConfig.class, SessionAuthenticationFilter.class})
class SecurityRegressionTest {
    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000030");
    private static final UUID RESOURCE_ID = UUID.fromString("00000000-0000-0000-0000-000000000031");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    @MockBean
    private EquipmentService equipmentService;

    @Test
    void rejectsSessionsForInactiveEmployees() throws Exception {
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.of(inactiveEmployee()));

        mockMvc.perform(get("/api/v1/equipment").session(sessionWithEmployee()))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(equipmentService);
    }

    @Test
    void rejectsSessionsForUnknownEmployees() throws Exception {
        when(employees.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/equipment").session(sessionWithEmployee()))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(equipmentService);
    }

    @Test
    void returnsTheSameGenericErrorForInvalidCredentials() throws Exception {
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
    void rejectsProtectedWritesWithoutACsrfToken() throws Exception {
        mockMvc.perform(delete("/api/v1/equipment/{id}", RESOURCE_ID)
                .with(user("admin@rentalvisualba.com").roles("ADMINISTRADOR")))
            .andExpect(status().isForbidden());

        verifyNoInteractions(equipmentService);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void allowsProtectedWritesWithACsrfToken() throws Exception {
        mockMvc.perform(delete("/api/v1/equipment/{id}", RESOURCE_ID).with(csrf()))
            .andExpect(status().isNoContent());

        verify(equipmentService).delete(RESOURCE_ID);
    }

    @Test
    void rejectsDirectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/v1/equipment"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(equipmentService);
    }

    @Test
    void rejectsUnauthenticatedPublicReservationRequests() throws Exception {
        mockMvc.perform(post("/api/v1/public/pre-reservations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void rejectsEmployeeAccessToPublicReservationRequests() throws Exception {
        mockMvc.perform(post("/api/v1/public/pre-reservations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void allowsConfiguredCorsOrigins() throws Exception {
        mockMvc.perform(options("/api/v1/equipment")
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void rejectsUnconfiguredCorsOrigins() throws Exception {
        mockMvc.perform(options("/api/v1/equipment")
                .header(HttpHeaders.ORIGIN, "https://evil.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
            .andExpect(status().isForbidden())
            .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void externalizesCookieAndCorsSettings() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));

        Properties properties = yaml.getObject();

        assertNotNull(properties);
        assertEquals(
            "${SESSION_COOKIE_HTTP_ONLY:true}",
            properties.getProperty("server.servlet.session.cookie.http-only")
        );
        assertEquals(
            "${SESSION_COOKIE_SECURE:false}",
            properties.getProperty("server.servlet.session.cookie.secure")
        );
        assertEquals(
            "${SESSION_COOKIE_SAME_SITE:lax}",
            properties.getProperty("server.servlet.session.cookie.same-site")
        );
        assertEquals(
            "${APP_CORS_ALLOWED_ORIGINS:http://localhost:3000}",
            properties.getProperty("app.cors.allowed-origins")
        );
    }

    private MockHttpSession sessionWithEmployee() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("authenticatedEmployee", EMPLOYEE_ID);
        return session;
    }

    private Employee inactiveEmployee() {
        Employee employee = new Employee(
            "inactivo@rentalvisualba.com",
            "Empleado Inactivo",
            EmployeeRole.RECEPCIONISTA,
            "encoded-password"
        );
        ReflectionTestUtils.setField(employee, "id", EMPLOYEE_ID);
        employee.setActive(false);
        return employee;
    }
}
