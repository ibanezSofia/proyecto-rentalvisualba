package com.rentalvisualba.customeruser;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.customeruser.controller.CustomerAuthController;
import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.customeruser.dto.CustomerLoginRequest;
import com.rentalvisualba.customeruser.entity.CustomerSession;
import com.rentalvisualba.customeruser.entity.CustomerUser;
import com.rentalvisualba.customeruser.service.CustomerAuthService;
import com.rentalvisualba.customeruser.service.CustomerAuthService.AuthenticatedCustomer;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.security.CustomerSessionAuthenticationFilter;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerAuthController.class)
@Import({
    SecurityConfig.class,
    SessionAuthenticationFilter.class,
    CustomerSessionAuthenticationFilter.class
})
class CustomerAuthApiContractTest {
    private static final String CUSTOMER_TOKEN = "a".repeat(43);
    private static final UUID CUSTOMER_ID = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private static final UUID CLIENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000102");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerAuthService authService;

    @MockBean
    private CustomerSessionService sessions;

    @MockBean
    private EmployeeRepository employees;

    @Test
    void registrationSetsIndependentHttpOnlyCustomerCookie() throws Exception {
        Instant expiresAt = Instant.now().plusSeconds(3600);
        when(authService.register(any())).thenReturn(authenticatedCustomer(expiresAt));

        mockMvc.perform(post("/api/v1/customer/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayName": "Cliente",
                      "email": "cliente@example.com",
                      "phone": "1122334455",
                      "documentNumber": "12345678",
                      "password": "un-password-seguro"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(CUSTOMER_ID.toString()))
            .andExpect(jsonPath("$.clientId").value(CLIENT_ID.toString()))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.allOf(
                    org.hamcrest.Matchers.containsString("CUSTOMER_SESSION=" + CUSTOMER_TOKEN),
                    org.hamcrest.Matchers.containsString("Path=/api/v1/customer"),
                    org.hamcrest.Matchers.containsString("HttpOnly"),
                    org.hamcrest.Matchers.containsString("SameSite=Lax")
                )));
    }

    @Test
    void meRejectsEmployeeSessionWithoutCustomerSessionCookie() throws Exception {
        var employeeSession = new org.springframework.mock.web.MockHttpSession();
        employeeSession.setAttribute(
            "authenticatedEmployee",
            UUID.fromString("00000000-0000-0000-0000-000000000103")
        );

        mockMvc.perform(get("/api/v1/customer/auth/me").session(employeeSession))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsTheProfileAndSetsTheCustomerCookie() throws Exception {
        Instant expiresAt = Instant.now().plusSeconds(3600);
        when(authService.login(any(CustomerLoginRequest.class)))
            .thenReturn(authenticatedCustomer(expiresAt));

        mockMvc.perform(post("/api/v1/customer/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "cliente@example.com",
                      "password": "un-password-seguro"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("cliente@example.com"))
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.containsString("CUSTOMER_SESSION=" + CUSTOMER_TOKEN)));
    }

    @Test
    void meReturnsProfileFromTheCustomerSessionCookie() throws Exception {
        Instant expiresAt = Instant.now().plusSeconds(3600);
        Client client = new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null);
        ReflectionTestUtils.setField(client, "id", CLIENT_ID);
        CustomerUser customer = new CustomerUser(client, "cliente@example.com", "hash");
        ReflectionTestUtils.setField(customer, "id", CUSTOMER_ID);
        CustomerSession session = new CustomerSession(customer, "session-hash", expiresAt);
        when(sessions.authenticate(CUSTOMER_TOKEN)).thenReturn(Optional.of(session));

        mockMvc.perform(get("/api/v1/customer/auth/me")
                .cookie(new Cookie(CustomerAuthController.SESSION_COOKIE_NAME, CUSTOMER_TOKEN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(CUSTOMER_ID.toString()))
            .andExpect(jsonPath("$.email").value("cliente@example.com"));
    }

    @Test
    void logoutRevokesCustomerSessionAndClearsOnlyItsCookie() throws Exception {
        mockMvc.perform(post("/api/v1/customer/auth/logout")
                .with(csrf())
                .cookie(new Cookie(CustomerAuthController.SESSION_COOKIE_NAME, CUSTOMER_TOKEN)))
            .andExpect(status().isNoContent())
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.allOf(
                    org.hamcrest.Matchers.containsString("CUSTOMER_SESSION="),
                    org.hamcrest.Matchers.containsString("Max-Age=0"),
                    org.hamcrest.Matchers.containsString("Path=/api/v1/customer")
                )));

        verify(sessions).revoke(CUSTOMER_TOKEN);
    }

    private AuthenticatedCustomer authenticatedCustomer(Instant expiresAt) {
        Client client = new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null);
        ReflectionTestUtils.setField(client, "id", CLIENT_ID);
        CustomerUser customer = new CustomerUser(client, "cliente@example.com", "hash");
        ReflectionTestUtils.setField(customer, "id", CUSTOMER_ID);
        return new AuthenticatedCustomer(
            CustomerProfile.from(customer, expiresAt),
            CUSTOMER_TOKEN
        );
    }
}
