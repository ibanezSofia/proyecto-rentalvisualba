package com.rentalvisualba.dashboard.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.dashboard.dto.DashboardKpisResponse;
import com.rentalvisualba.dashboard.dto.DashboardSummaryResponse;
import com.rentalvisualba.dashboard.service.DashboardSummaryService;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DashboardController.class)
@Import({SecurityConfig.class, SessionAuthenticationFilter.class})
class DashboardControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardSummaryService service;

    @MockBean
    private CustomerSessionService customerSessions;

    @MockBean
    private EmployeeRepository employees;

    @BeforeEach
    void setUp() {
        when(service.getSummary()).thenReturn(new DashboardSummaryResponse(
            new DashboardKpisResponse(
                new BigDecimal("420000.00"),
                new BigDecimal("12.5"),
                3,
                8,
                12,
                new BigDecimal("33.3")
            ),
            List.of(),
            List.of()
        ));
    }

    @Test
    void rejectsRequestsWithoutAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsReceptionUsers() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "TECNICO")
    void rejectsTechnicalUsers() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void returnsTheSummaryForAdministrators() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kpis.monthlyRevenue").value(420000.0))
            .andExpect(jsonPath("$.kpis.activeRentals").value(3));
        verify(service).getSummary();
    }
}
