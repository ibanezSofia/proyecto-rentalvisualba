package com.rentalvisualba.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rentalvisualba.inventory.dto.InventoryQuery;
import com.rentalvisualba.inventory.entity.CombinedState;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.inventory.service.InventoryService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "INVENTORY_DB_INTEGRATION", matches = "true")
class InventoryDatabaseIntegrationTest {
    @Autowired
    private InventoryService inventory;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void filtersAndPaginatesServerSide() {
        var first = inventory.list(query(null, null, null, null, null, null, null), PageRequest.of(0, 2));
        assertEquals(2, first.items().size());
        assertTrue(first.page().totalElements() >= 5);
        assertEquals((int) Math.ceil(first.page().totalElements() / 2.0), first.page().totalPages());

        var second = inventory.list(query(null, null, null, null, null, null, null), PageRequest.of(1, 2));
        assertEquals(2, second.items().size());
        assertFalse(first.items().get(0).id().equals(second.items().get(0).id()));

        var kits = inventory.list(query(null, "KIT", null, null, null, null, null), PageRequest.of(0, 50));
        assertTrue(kits.items().stream().allMatch(item -> item.itemType().equals("KIT")));

        var depot = inventory.list(
            query(null, null, null, null, LocationStatus.IN_DEPOT, null, null), PageRequest.of(0, 50));
        assertFalse(depot.items().isEmpty());
        assertTrue(depot.items().stream()
            .allMatch(item -> item.itemType().equals("EQUIPMENT")
                && item.locationStatus().equals("IN_DEPOT")));

        var optimal = inventory.list(
            query(null, "EQUIPMENT", null, null, null, TechnicalStatus.OPTIMAL, null), PageRequest.of(0, 50));
        assertFalse(optimal.items().isEmpty());
        assertTrue(optimal.items().stream()
            .allMatch(item -> item.technicalStatus().equals("OPTIMAL")));

        var zoned = inventory.list(query(null, "EQUIPMENT", null,
            UUID.fromString("00000000-0000-0000-0000-000000000001"), null, null, null), PageRequest.of(0, 50));
        assertFalse(zoned.items().isEmpty());
        assertTrue(zoned.items().stream()
            .allMatch(item -> item.locationZoneName().equals("Estante A1")));

        var search = inventory.list(query("sony", null, null, null, null, null, null), PageRequest.of(0, 50));
        assertEquals(1, search.items().size());
        assertEquals("DEMO-EQ-001", search.items().get(0).code());
    }

    @Test
    void availabilityExcludesEquipmentWithActiveRental() {
        var rented = inventory.list(query(null, "EQUIPMENT", null, null, null, null, CombinedState.RENTED.name()),
            PageRequest.of(0, 50));
        assertTrue(rented.items().stream().anyMatch(item -> item.code().equals("DEMO-EQ-001")));
        assertTrue(rented.items().stream().noneMatch(item -> item.available() || item.editable()));
        assertTrue(rented.items().stream().allMatch(item -> item.locationStatus().equals("RENTED")));

        var available = inventory.list(query(null, "EQUIPMENT", null, null, null, null, CombinedState.AVAILABLE.name()),
            PageRequest.of(0, 50));
        assertFalse(available.items().isEmpty());
        assertTrue(available.items().stream()
            .allMatch(item -> item.available() && item.editable()
                && item.locationStatus().equals("IN_DEPOT") && item.technicalStatus().equals("OPTIMAL")));
    }

    @Test
    @Transactional
    void kitIsUnavailableWhenAComponentIsInAnActiveRental() {
        UUID kitId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO kits (id, kit_code, name, daily_price, version, created_at, updated_at)
            VALUES (?, 'TEST-KIT-RENTED', 'Kit con componente alquilado', 1000, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """, kitId);
        jdbc.update("""
            INSERT INTO kit_components (kit_id, equipment_id)
            VALUES (?, '00000000-0000-0000-0000-000000000201')
            """, kitId);

        var result = inventory.list(query("componente alquilado", null, null, null, null, null, null),
            PageRequest.of(0, 10));
        assertEquals(1, result.items().size());
        assertFalse(result.items().get(0).available());
        assertTrue(result.items().get(0).editable());

        var unavailable = inventory.list(query("componente alquilado", "KIT", null, null, null, null,
            CombinedState.NEEDS_ATTENTION.name()), PageRequest.of(0, 10));
        assertEquals(1, unavailable.items().size());
    }

    private InventoryQuery query(
        String q,
        String itemType,
        String category,
        UUID locationZoneId,
        LocationStatus locationStatus,
        TechnicalStatus technicalStatus,
        String combinedState
    ) {
        return new InventoryQuery(
            q, itemType, category, locationZoneId, locationStatus, technicalStatus, null, combinedState, null, null);
    }
}
