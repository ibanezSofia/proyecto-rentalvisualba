package com.rentalvisualba.prereservation;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.prereservation.controller.CustomerPreReservationController;
import com.rentalvisualba.prereservation.dto.CustomerPreReservationRequest;
import com.rentalvisualba.prereservation.dto.PreReservationResponse;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import com.rentalvisualba.prereservation.service.PreReservationService;
import com.rentalvisualba.security.CustomerSessionAuthenticationFilter;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerPreReservationController.class)
@Import({
    SecurityConfig.class,
    SessionAuthenticationFilter.class,
    CustomerSessionAuthenticationFilter.class
})
class CustomerPreReservationApiContractTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PreReservationService preReservations;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    @Test
    void createsRequestUsingClientFromAuthenticatedCustomerSession() throws Exception {
        UUID clientId = UUID.randomUUID();
        UUID equipmentId = UUID.randomUUID();
        CustomerProfile profile = new CustomerProfile(
            UUID.randomUUID(),
            clientId,
            "Cliente",
            "cliente@example.com",
            Instant.parse("2026-11-04T00:00:00Z")
        );
        CustomerPreReservationRequest request = new CustomerPreReservationRequest(
            LocalDate.parse("2026-11-10"),
            LocalDate.parse("2026-11-12"),
            List.of(equipmentId)
        );
        when(preReservations.createForCustomer(clientId, request)).thenReturn(
            new PreReservationResponse(
                UUID.randomUUID(),
                clientId,
                "Cliente",
                "cliente@example.com",
                request.startDate(),
                request.endDate(),
                new BigDecimal("376.50"),
                PreReservationStatus.PENDIENTE,
                "OK",
                null,
                List.of(),
                Instant.parse("2026-11-03T00:00:00Z"),
                Instant.parse("2026-11-03T00:00:00Z")
            )
        );

        mockMvc.perform(post("/api/v1/customer/pre-reservations")
                .with(csrf())
                .with(authentication(new UsernamePasswordAuthenticationToken(
                    profile,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                )))
                .contentType("application/json")
                .content("""
                    {
                      "startDate": "2026-11-10",
                      "endDate": "2026-11-12",
                      "equipmentIds": ["%s"]
                    }
                    """.formatted(equipmentId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.clientId").value(clientId.toString()))
            .andExpect(jsonPath("$.totalAmount").value(376.50));

        verify(preReservations).createForCustomer(eq(clientId), eq(request));
    }

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/customer/pre-reservations")
                .with(csrf())
                .contentType("application/json")
                .content("""
                    {
                      "startDate": "2026-11-10",
                      "endDate": "2026-11-12",
                      "equipmentIds": ["%s"]
                    }
                    """.formatted(UUID.randomUUID())))
            .andExpect(status().isUnauthorized());
    }
}
