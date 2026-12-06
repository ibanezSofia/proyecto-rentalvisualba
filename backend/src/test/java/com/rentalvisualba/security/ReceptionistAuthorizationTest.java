package com.rentalvisualba.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rentalvisualba.client.controller.ClientController;
import com.rentalvisualba.client.dto.ClientResponse;
import com.rentalvisualba.client.dto.ClientManagementPageResponse;
import com.rentalvisualba.client.dto.ClientManagementResponse;
import com.rentalvisualba.client.dto.ClientStatus;
import com.rentalvisualba.client.entity.ClientRisk;
import com.rentalvisualba.client.service.ClientService;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import com.rentalvisualba.dashboard.controller.DashboardController;
import com.rentalvisualba.dashboard.service.DashboardSummaryService;
import com.rentalvisualba.employee.controller.EmployeeController;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import com.rentalvisualba.employee.service.EmployeeService;
import com.rentalvisualba.equipment.controller.EquipmentController;
import com.rentalvisualba.equipment.service.EquipmentService;
import com.rentalvisualba.inventory.controller.InventoryController;
import com.rentalvisualba.inventory.dto.InventoryResponse;
import com.rentalvisualba.inventory.service.InventoryService;
import com.rentalvisualba.kit.controller.KitController;
import com.rentalvisualba.kit.service.KitService;
import com.rentalvisualba.location.controller.LocationZoneController;
import com.rentalvisualba.location.service.LocationZoneService;
import com.rentalvisualba.returnoperation.controller.ReturnController;
import com.rentalvisualba.returnoperation.service.ReturnService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({
    ClientController.class,
    EquipmentController.class,
    KitController.class,
    LocationZoneController.class,
    EmployeeController.class,
    DashboardController.class,
    ReturnController.class,
    InventoryController.class
})
@Import({SecurityConfig.class, SessionAuthenticationFilter.class})
class ReceptionistAuthorizationTest {
    private static final UUID RESOURCE_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientService clientService;

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private KitService kitService;

    @MockBean
    private LocationZoneService locationZoneService;

    @MockBean
    private EmployeeService employeeService;

    @MockBean
    private DashboardSummaryService dashboardService;

    @MockBean
    private ReturnService returnService;

    @MockBean
    private InventoryService inventoryService;

    @MockBean
    private EmployeeRepository employees;

    @MockBean
    private CustomerSessionService customerSessions;

    @BeforeEach
    void setUp() {
        when(clientService.list()).thenReturn(List.of());
        when(equipmentService.list(any(), any())).thenReturn(Page.empty());
        when(kitService.list()).thenReturn(List.of());
        when(locationZoneService.list()).thenReturn(List.of());
        when(inventoryService.list(any(), any())).thenReturn(
            new InventoryResponse(List.of(), new InventoryResponse.PageMetadata(0, 50, 0, 0))
        );
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void allowsReceptionistOperationalReads() throws Exception {
        mockMvc.perform(get("/api/v1/clients")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/equipment")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/kits")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/locations")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/inventory")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void allowsReceptionistToSearchActiveClientsButNotInactiveOnes() throws Exception {
        when(clientService.search(0, 20, "", ClientStatus.ACTIVE))
            .thenReturn(new ClientManagementPageResponse(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/clients/management"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items").isArray());

        mockMvc.perform(get("/api/v1/clients/management").param("status", "INACTIVE"))
            .andExpect(status().isForbidden());

        verify(clientService).search(0, 20, "", ClientStatus.ACTIVE);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsReceptionistCustomerLifecycleChanges() throws Exception {
        mockMvc.perform(patch("/api/v1/clients/{id}/status", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isForbidden());

        verifyNoInteractions(clientService);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void allowsAdministratorToChangeCustomerLifecycle() throws Exception {
        when(clientService.updateStatus(RESOURCE_ID, false)).thenReturn(
            new ClientManagementResponse(
                RESOURCE_ID, "Cliente", "cliente@example.com", "123456789",
                "12345678", false, Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
            )
        );

        mockMvc.perform(patch("/api/v1/clients/{id}/status", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false));

        verify(clientService).updateStatus(RESOURCE_ID, false);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void requiresAnExplicitCustomerLifecycleValue() throws Exception {
        mockMvc.perform(patch("/api/v1/clients/{id}/status", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(clientService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void allowsReceptionistToCreateClients() throws Exception {
        when(clientService.create(any())).thenReturn(new ClientResponse(
            RESOURCE_ID,
            "Cliente",
            "cliente@example.com",
            "123456789",
            "12345678",
            ClientRisk.VERDE,
            null,
            Instant.parse("2026-01-01T10:00:00Z"),
            Instant.parse("2026-01-01T10:00:00Z")
        ));

        mockMvc.perform(post("/api/v1/clients")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayName": "Cliente",
                      "email": "cliente@example.com",
                      "phone": "123456789",
                      "documentNumber": "12345678"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("cliente@example.com"));

        verify(clientService).create(any());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsDeviceAndKitDeletion() throws Exception {
        mockMvc.perform(delete("/api/v1/equipment/{id}", RESOURCE_ID).with(csrf()))
            .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/kits/{id}", RESOURCE_ID).with(csrf()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(equipmentService, kitService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsEquipmentAndKitWrites() throws Exception {
        mockMvc.perform(post("/api/v1/equipment")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Cámara",
                      "category": "Camaras",
                      "dailyPrice": 1000.00,
                      "locationZoneId": "%s"
                    }
                    """.formatted(RESOURCE_ID)))
            .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/equipment/{id}", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Cámara",
                      "category": "Camaras",
                      "dailyPrice": 1000.00,
                      "locationZoneId": "%s",
                      "locationStatus": "IN_DEPOT",
                      "technicalStatus": "OPTIMAL",
                      "version": 0
                    }
                    """.formatted(RESOURCE_ID)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/kits")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Kit",
                      "dailyPrice": 1000.00,
                      "componentEquipmentIds": ["%s"]
                    }
                    """.formatted(RESOURCE_ID)))
            .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/kits/{id}", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Kit",
                      "dailyPrice": 1000.00,
                      "componentEquipmentIds": ["%s"],
                      "version": 0
                    }
                    """.formatted(RESOURCE_ID)))
            .andExpect(status().isForbidden());

        verifyNoInteractions(equipmentService, kitService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsLocationCreationAndModification() throws Exception {
        mockMvc.perform(post("/api/v1/locations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Nueva zona"
                    }
                    """))
            .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/locations/{id}", RESOURCE_ID).with(csrf()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(locationZoneService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsEmployeeAndPermissionAdministration() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/employees")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "empleado@rentalvisualba.com",
                      "displayName": "Empleado",
                      "role": "TECNICO",
                      "temporaryPassword": "temporal"
                    }
                    """))
            .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/employees/{id}", RESOURCE_ID)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "displayName": "Empleado",
                      "role": "TECNICO",
                      "active": true
                    }
                    """))
            .andExpect(status().isForbidden());

        verifyNoInteractions(employeeService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsFinanceDashboardAccess() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
            .andExpect(status().isForbidden());

        verifyNoInteractions(dashboardService);
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void rejectsTechnicianOnlyReturnOperations() throws Exception {
        mockMvc.perform(get("/api/v1/returns/assigned"))
            .andExpect(status().isForbidden());

        verifyNoInteractions(returnService);
    }
}
