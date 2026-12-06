package com.rentalvisualba.equipment;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.equipment.controller.PublicEquipmentController;
import com.rentalvisualba.equipment.dto.CatalogEquipmentResponse;
import com.rentalvisualba.equipment.service.EquipmentService;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.security.CustomerSessionAuthenticationFilter;
import com.rentalvisualba.security.SecurityConfig;
import com.rentalvisualba.security.SessionAuthenticationFilter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PublicEquipmentController.class)
@Import({
    SecurityConfig.class,
    SessionAuthenticationFilter.class,
    CustomerSessionAuthenticationFilter.class
})
class PublicCatalogApiContractTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    @Test
    void catalogIsPublicAndPassesSearchAndDateFiltersToService() throws Exception {
        UUID equipmentId = UUID.fromString("00000000-0000-0000-0000-000000000201");
        when(equipmentService.searchPublicCatalog(
            "sony",
            "Cámaras",
            LocalDate.parse("2026-11-10"),
            LocalDate.parse("2026-11-12"),
            true
        )).thenReturn(List.of(new CatalogEquipmentResponse(
            equipmentId,
            "EQ-201",
            "Sony FX6",
            "Cámaras",
            new BigDecimal("42000.00"),
            "Estante A1",
            LocationStatus.IN_DEPOT,
            TechnicalStatus.OPTIMAL,
            true,
            List.of(),
            LocalDate.parse("2026-11-10"),
            LocalDate.parse("2026-11-12")
        )));

        mockMvc.perform(get("/api/v1/public/catalog")
                .param("q", "sony")
                .param("category", "Cámaras")
                .param("startDate", "2026-11-10")
                .param("endDate", "2026-11-12")
                .param("availableOnly", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(equipmentId.toString()))
            .andExpect(jsonPath("$[0].available").value(true))
            .andExpect(jsonPath("$[0].availabilityReasons").isEmpty())
            .andExpect(jsonPath("$[0].startDate").value("2026-11-10"))
            .andExpect(jsonPath("$[0].endDate").value("2026-11-12"));

        verify(equipmentService).searchPublicCatalog(
            "sony",
            "Cámaras",
            LocalDate.parse("2026-11-10"),
            LocalDate.parse("2026-11-12"),
            true
        );
    }

    @Test
    void catalogRejectsInvalidDateParameters() throws Exception {
        mockMvc.perform(get("/api/v1/public/catalog").param("startDate", "not-a-date"))
            .andExpect(status().isBadRequest());
    }
}
