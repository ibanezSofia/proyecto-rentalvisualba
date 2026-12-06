package com.rentalvisualba.returnoperation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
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

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "RETURNS_DB_INTEGRATION", matches = "true")
class ReturnDatabaseIntegrationTest {
    private static final String TECNICO_EMAIL = "tecnico-returns@example.com";
    private static final String RENTAL_ITEM_ONE = "00000000-0000-0000-0000-000000000401";
    private static final String RENTAL_ITEM_TWO = "00000000-0000-0000-0000-000000000402";
    private static final String EQUIPMENT_ONE = "00000000-0000-0000-0000-000000000201";
    private static final String EQUIPMENT_TWO = "00000000-0000-0000-0000-000000000202";
    private static final String ACTIVE_RENTAL = "00000000-0000-0000-0000-000000000301";
    private static final String SUGGESTED_ZONE = "00000000-0000-0000-0000-000000000001";
    private static final String DESTINATION_ZONE = "00000000-0000-0000-0000-000000000002";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepare() {
        jdbc.update("""
                INSERT INTO employees (id, email, display_name, role, active, password_hash, created_at, updated_at)
                VALUES ('00000000-0000-0000-0000-000000000901', ?, 'Técnico de devoluciones', 'TECNICO', TRUE,
                        'not-used', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                ON CONFLICT (email) DO NOTHING
                """, TECNICO_EMAIL);
        cleanup();
    }

    @AfterEach
    void cleanup() {
        jdbc.update("""
                DELETE FROM audit_events
                WHERE (resource_type = 'ReturnOperation' AND resource_id IN (
                    SELECT id FROM return_operations WHERE rental_item_id IN (?::uuid, ?::uuid)))
                   OR (resource_type = 'Rental' AND resource_id = ?::uuid)
                """, RENTAL_ITEM_ONE, RENTAL_ITEM_TWO, ACTIVE_RENTAL);
        jdbc.update("DELETE FROM return_operations WHERE rental_item_id IN (?::uuid, ?::uuid)",
                RENTAL_ITEM_ONE, RENTAL_ITEM_TWO);
        jdbc.update(
                "UPDATE equipment SET location_zone_id = ?::uuid, location_status = 'RENTED', technical_status = 'OPTIMAL' WHERE id IN (?::uuid, ?::uuid)",
                SUGGESTED_ZONE, EQUIPMENT_ONE, EQUIPMENT_TWO);
        jdbc.update(
                "UPDATE rentals SET status = 'ACTIVE', late_fee_amount = 0.00 WHERE id = ?::uuid",
                ACTIVE_RENTAL);
    }

    @Test
    @WithMockUser(username = TECNICO_EMAIL, roles = "TECNICO")
    void listsOnlyPendingReturnsFromActiveRentals() throws Exception {
        mvc.perform(get("/api/v1/returns/assigned"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].returnId").exists())
                .andExpect(jsonPath("$[0].equipmentCode").exists())
                .andExpect(jsonPath("$[0].rentalEndDate").exists())
                .andExpect(jsonPath("$[0].suggestedZoneId").value(SUGGESTED_ZONE))
                .andExpect(jsonPath("$[0].suggestedZoneName").value("Estante A1"));
    }

    @Test
    @WithMockUser(username = TECNICO_EMAIL, roles = "TECNICO")
    void recordsNotReceivedWithoutChangingEquipmentOrCompletingRental() throws Exception {
        mvc.perform(post("/api/v1/returns/{id}/check-in", RENTAL_ITEM_ONE)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"received":false,"observations":"El cliente no lo trajo."}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.received").value(false));

        assertEquals("RENTED", equipmentStatus(EQUIPMENT_ONE, "location_status"));
        assertEquals("ACTIVE", jdbc.queryForObject(
                "SELECT status FROM rentals WHERE id = ?::uuid", String.class, ACTIVE_RENTAL));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM return_operations WHERE rental_item_id = ?::uuid AND received = FALSE",
                Integer.class, RENTAL_ITEM_ONE));
        mvc.perform(get("/api/v1/returns/equipment/{id}/calendar", EQUIPMENT_ONE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].eventType").value("RETURN_NOT_RECEIVED"));
    }

    @Test
    @WithMockUser(username = TECNICO_EMAIL, roles = "TECNICO")
    void allTrueChecklistReturnsEquipmentAndCompletesRental() throws Exception {
        checkIn(RENTAL_ITEM_ONE, true).andExpect(status().isOk())
                .andExpect(jsonPath("$.lateFeeFinalized").value(false))
                .andExpect(jsonPath("$.locationStatus").value("IN_DEPOT"))
                .andExpect(jsonPath("$.technicalStatus").value("OPTIMAL"));

        assertEquals("IN_DEPOT", equipmentStatus(EQUIPMENT_ONE, "location_status"));
        assertEquals(DESTINATION_ZONE, equipmentStatus(EQUIPMENT_ONE, "location_zone_id::text"));
        assertEquals("ACTIVE", jdbc.queryForObject(
                "SELECT status FROM rentals WHERE id = ?::uuid", String.class, ACTIVE_RENTAL));

        String finalResponse = checkIn(RENTAL_ITEM_TWO, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lateFeeFinalized").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals("IN_DEPOT", equipmentStatus(EQUIPMENT_TWO, "location_status"));
        assertEquals("COMPLETED", jdbc.queryForObject(
                "SELECT status FROM rentals WHERE id = ?::uuid", String.class, ACTIVE_RENTAL));
        BigDecimal returnedLateFee = objectMapper.readTree(finalResponse)
                .get("rentalLateFeeAmount")
                .decimalValue();
        BigDecimal storedLateFee = jdbc.queryForObject(
                "SELECT late_fee_amount FROM rentals WHERE id = ?::uuid",
                BigDecimal.class,
                ACTIVE_RENTAL);
        assertEquals(0, returnedLateFee.compareTo(storedLateFee));
        assertEquals(2, auditCount("RETURN_CHECKED_IN"));
        assertEquals(1, auditCount("RENTAL_COMPLETED"));
    }

    @Test
    @WithMockUser(username = TECNICO_EMAIL, roles = "TECNICO")
    void falseChecklistMovesEquipmentToWorkshopAndRequiresObservations() throws Exception {
        checkIn(RENTAL_ITEM_ONE, false).andExpect(status().isBadRequest());
        assertEquals("RENTED", equipmentStatus(EQUIPMENT_ONE, "location_status"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM return_operations", Integer.class));
        assertEquals(0, auditCount("RETURN_CHECKED_IN"));

        mvc.perform(post("/api/v1/returns/{id}/check-in", RENTAL_ITEM_ONE)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"received":true,"functioning":true,"accessoriesComplete":true,"newPhysicalDamage":true,
                         "destinationStatus":"IN_WORKSHOP","technicalStatus":"UNDER_TECHNICAL_REVIEW",
                         "observations":"Golpe en la carcasa"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationStatus").value("IN_WORKSHOP"))
                .andExpect(jsonPath("$.technicalStatus").value("UNDER_TECHNICAL_REVIEW"));

        assertEquals("IN_WORKSHOP", equipmentStatus(EQUIPMENT_ONE, "location_status"));
        assertEquals("UNDER_TECHNICAL_REVIEW", equipmentStatus(EQUIPMENT_ONE, "technical_status"));
    }

    @Test
    @WithMockUser(username = TECNICO_EMAIL, roles = "TECNICO")
    void rejectsDuplicateCheckInWithoutMutatingAgain() throws Exception {
        checkIn(RENTAL_ITEM_ONE, true).andExpect(status().isOk());
        checkIn(RENTAL_ITEM_ONE, true).andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM return_operations", Integer.class));
        assertEquals(1, auditCount("RETURN_CHECKED_IN"));
    }

    @Test
    @WithMockUser(username = "admin-returns@example.com", roles = "ADMINISTRADOR")
    void rejectsNonTechnicianRoles() throws Exception {
        mvc.perform(get("/api/v1/returns/assigned")).andExpect(status().isForbidden());
        checkIn(RENTAL_ITEM_ONE, true).andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions checkIn(String returnId, boolean allTrue)
            throws Exception {
        String body = allTrue
                ? """
                        {"received":true,"functioning":true,"accessoriesComplete":true,"newPhysicalDamage":false,
                         "destinationStatus":"IN_DEPOT","technicalStatus":"OPTIMAL","locationZoneId":"%s"}
                        """.formatted(DESTINATION_ZONE)
                : """
                        {"received":true,"functioning":true,"accessoriesComplete":true,"newPhysicalDamage":true,
                         "destinationStatus":"IN_WORKSHOP","technicalStatus":"UNDER_TECHNICAL_REVIEW"}
                        """;
        return mvc.perform(post("/api/v1/returns/{id}/check-in", returnId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String equipmentStatus(String equipmentId, String column) {
        return jdbc.queryForObject(
                "SELECT " + column + " FROM equipment WHERE id = ?::uuid", String.class, equipmentId);
    }

    private int auditCount(String action) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_events WHERE action = ?", Integer.class, action);
    }
}
