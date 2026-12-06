package com.rentalvisualba.inventory;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "INVENTORY_DB_INTEGRATION", matches = "true")
class InventoryConflictApiTest {
    private static final String ADMIN_EMAIL = "admin-inventory@example.com";
    private static final UUID RENTED_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID AVAILABLE_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000203");
    private static final UUID ZONE_WITH_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepare() {
        jdbc.update("""
            INSERT INTO employees (id, email, display_name, role, active, password_hash, created_at, updated_at)
            VALUES ('00000000-0000-0000-0000-000000000903', ?, 'Admin de inventario', 'ADMINISTRADOR', TRUE,
                    'not-used', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (email) DO NOTHING
            """, ADMIN_EMAIL);
    }

    @Test
    @Transactional
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void blocksEditsWhenTheRentalIsActiveEvenIfLocationStatusIsStale() throws Exception {
        jdbc.update("UPDATE equipment SET location_status = 'IN_DEPOT' WHERE id = ?::uuid", RENTED_EQUIPMENT);

        mvc.perform(put("/api/v1/equipment/{id}", RENTED_EQUIPMENT)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody(0, ZONE_WITH_EQUIPMENT)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EQUIPMENT_RENTED"))
            .andExpect(jsonPath("$.details.equipmentCode").value("DEMO-EQ-001"));
    }

    @Test
    @Transactional
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void returnsStableCodeForOptimisticVersionConflict() throws Exception {
        mvc.perform(put("/api/v1/equipment/{id}", AVAILABLE_EQUIPMENT)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody(99, ZONE_WITH_EQUIPMENT)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("OPTIMISTIC_VERSION_CONFLICT"));
    }

    @Test
    @Transactional
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void returnsStableCodeForInvalidLocationZone() throws Exception {
        mvc.perform(put("/api/v1/equipment/{id}", AVAILABLE_EQUIPMENT)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody(0, UUID.randomUUID())))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_LOCATION_ZONE"));
    }

    @Test
    @Transactional
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void returnsAffectedCodesWhenDeletingAZoneInUse() throws Exception {
        mvc.perform(delete("/api/v1/locations/{id}", ZONE_WITH_EQUIPMENT).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("LOCATION_ZONE_IN_USE"))
            .andExpect(jsonPath("$.details.equipmentCodes", not(empty())))
            .andExpect(jsonPath("$.details.equipmentCodes", hasSize(org.hamcrest.Matchers.greaterThan(0))));
    }

    @Test
    @Transactional
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void deletesAnUnreferencedZone() throws Exception {
        UUID zoneId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO location_zones (id, name, active, created_at, updated_at)
            VALUES (?::uuid, 'Zona temporal de prueba', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, zoneId);

        mvc.perform(delete("/api/v1/locations/{id}", zoneId).with(csrf()))
            .andExpect(status().isNoContent());
    }

    private String updateBody(long version, UUID zoneId) {
        return """
            {
              "name": "Equipo demo",
              "category": "Camaras",
              "dailyPrice": 1000.00,
              "locationZoneId": "%s",
              "locationStatus": "IN_DEPOT",
              "technicalStatus": "OPTIMAL",
              "version": %d
            }
            """.formatted(zoneId, version);
    }
}
