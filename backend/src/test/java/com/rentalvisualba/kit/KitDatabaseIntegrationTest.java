package com.rentalvisualba.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rentalvisualba.inventory.dto.InventoryQuery;
import com.rentalvisualba.inventory.service.InventoryService;
import com.rentalvisualba.kit.dto.KitRequests;
import com.rentalvisualba.kit.dto.KitResponse;
import com.rentalvisualba.kit.service.KitService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "KIT_DB_INTEGRATION", matches = "true")
class KitDatabaseIntegrationTest {
    private static final String ADMIN_EMAIL = "admin-kits@example.com";
    private static final UUID ACTIVE_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID AVAILABLE_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000203");
    private static final UUID SECOND_AVAILABLE_EQUIPMENT = UUID.fromString("00000000-0000-0000-0000-000000000204");
    private static final UUID TEST_RENTAL_ITEM = UUID.fromString("00000000-0000-0000-0000-000000000450");

    @Autowired
    private KitService kits;

    @Autowired
    private InventoryService inventory;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepare() {
        jdbc.update("""
            INSERT INTO employees (id, email, display_name, role, active, password_hash, created_at, updated_at)
            VALUES ('00000000-0000-0000-0000-000000000902', ?, 'Admin de kits', 'ADMINISTRADOR', TRUE,
                    'not-used', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (email) DO NOTHING
            """, ADMIN_EMAIL);
        cleanup();
    }

    @AfterEach
    void cleanup() {
        jdbc.update("DELETE FROM rental_items WHERE id = ?::uuid", TEST_RENTAL_ITEM);
        jdbc.update("DELETE FROM kits WHERE name LIKE 'Test %'");
        jdbc.update("""
            UPDATE equipment
            SET location_status = 'IN_DEPOT', technical_status = 'OPTIMAL'
            WHERE id IN (?::uuid, ?::uuid)
            """, AVAILABLE_EQUIPMENT, SECOND_AVAILABLE_EQUIPMENT);
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void rejectsEmptyComponentListAtServiceBoundary() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit vacío", List.of())));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertTrue(error.getReason().contains("al menos un equipo"));
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void rejectsDuplicateAndUnknownComponents() {
        ResponseStatusException duplicate = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit duplicado", List.of(AVAILABLE_EQUIPMENT, AVAILABLE_EQUIPMENT))));
        assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());

        ResponseStatusException unknown = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit inexistente", List.of(UUID.randomUUID()))));
        assertEquals(HttpStatus.CONFLICT, unknown.getStatusCode());
        assertTrue(unknown.getReason().contains("no existen"));
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void rejectsRentedAndCommittedComponents() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit alquilado", List.of(ACTIVE_EQUIPMENT))));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("alquilado o comprometido"));
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void rejectsComponentsOutsideDepotOrWithoutOptimalTechnicalState() {
        jdbc.update("UPDATE equipment SET location_status = 'IN_WORKSHOP' WHERE id = ?::uuid", AVAILABLE_EQUIPMENT);
        ResponseStatusException workshop = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit taller", List.of(AVAILABLE_EQUIPMENT))));
        assertEquals(HttpStatus.CONFLICT, workshop.getStatusCode());
        assertTrue(workshop.getReason().contains("no está en depósito"));

        jdbc.update("""
            UPDATE equipment SET location_status = 'IN_DEPOT', technical_status = 'IN_REPAIR'
            WHERE id = ?::uuid
            """, AVAILABLE_EQUIPMENT);
        ResponseStatusException technical = assertThrows(ResponseStatusException.class,
            () -> kits.create(createRequest("Test kit técnico", List.of(AVAILABLE_EQUIPMENT))));
        assertEquals(HttpStatus.CONFLICT, technical.getStatusCode());
        assertTrue(technical.getReason().contains("no está en estado técnico óptimo"));
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void derivesAvailabilityFromCurrentComponentState() {
        KitResponse kit = kits.create(createRequest(
            "Test kit disponible", List.of(AVAILABLE_EQUIPMENT, SECOND_AVAILABLE_EQUIPMENT)));
        assertTrue(kit.available());
        assertTrue(kit.editable());

        jdbc.update("UPDATE equipment SET location_status = 'IN_WORKSHOP' WHERE id = ?::uuid", AVAILABLE_EQUIPMENT);
        KitResponse workshop = kits.get(kit.id());
        assertFalse(workshop.available());
        assertTrue(workshop.editable());
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void inventoryDerivesUnavailableFromWorkshopComponent() {
        kits.create(createRequest(
            "Test kit inventario", List.of(AVAILABLE_EQUIPMENT, SECOND_AVAILABLE_EQUIPMENT)));
        jdbc.update("UPDATE equipment SET location_status = 'IN_WORKSHOP' WHERE id = ?::uuid", AVAILABLE_EQUIPMENT);

        var result = inventory.list(new InventoryQuery(
            "Test kit inventario", "KIT", null, null, null, null, null, null, null, null), PageRequest.of(0, 10));

        assertEquals(1, result.items().size());
        var item = result.items().get(0);
        assertFalse(item.available());
        assertTrue(item.editable());
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void rejectsAddingUnavailableComponentToExistingKit() {
        KitResponse kit = kits.create(createRequest("Test kit editable", List.of(AVAILABLE_EQUIPMENT)));
        jdbc.update("""
            UPDATE equipment SET technical_status = 'UNDER_TECHNICAL_REVIEW'
            WHERE id = ?::uuid
            """, SECOND_AVAILABLE_EQUIPMENT);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> kits.update(kit.id(), updateRequest(
                "Test kit ampliado", List.of(AVAILABLE_EQUIPMENT, SECOND_AVAILABLE_EQUIPMENT), kit.version())));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("solo puede incorporar equipos disponibles"));
    }

    @Test
    @WithMockUser(username = ADMIN_EMAIL, roles = "ADMINISTRADOR")
    void blocksUpdateAndDeleteWhenKitHasAnActiveRentalComponent() {
        KitResponse kit = kits.create(createRequest("Test kit comprometido", List.of(AVAILABLE_EQUIPMENT)));
        jdbc.update("""
            INSERT INTO rental_items (id, rental_id, equipment_id, daily_price, created_at, updated_at)
            VALUES (?::uuid, '00000000-0000-0000-0000-000000000301'::uuid, ?::uuid, 1000,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, TEST_RENTAL_ITEM, AVAILABLE_EQUIPMENT);

        KitResponse rented = kits.get(kit.id());
        assertFalse(rented.available());
        assertFalse(rented.editable());

        ResponseStatusException update = assertThrows(ResponseStatusException.class,
            () -> kits.update(kit.id(), updateRequest(
                "Test kit comprometido editado", List.of(AVAILABLE_EQUIPMENT), rented.version())));
        assertEquals(HttpStatus.CONFLICT, update.getStatusCode());
        assertTrue(update.getReason().contains("componentes alquilados"));

        ResponseStatusException delete = assertThrows(ResponseStatusException.class,
            () -> kits.delete(kit.id()));
        assertEquals(HttpStatus.CONFLICT, delete.getStatusCode());
        assertTrue(delete.getReason().contains("componentes alquilados"));
    }

    private KitRequests.Create createRequest(String name, List<UUID> components) {
        return new KitRequests.Create(name, new BigDecimal("1000.00"), components);
    }

    private KitRequests.Update updateRequest(String name, List<UUID> components, long version) {
        return new KitRequests.Update(name, new BigDecimal("1200.00"), components, version);
    }
}
