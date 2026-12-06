package com.rentalvisualba.availability.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.availability.dto.AvailabilityRequest;
import com.rentalvisualba.availability.dto.AvailabilityRequest.Item;
import com.rentalvisualba.availability.dto.AvailabilityResponse;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.InventoryItemType;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.kit.entity.Kit;
import com.rentalvisualba.kit.entity.KitComponent;
import com.rentalvisualba.kit.repository.KitRepository;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import com.rentalvisualba.prereservation.repository.PreReservationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {
    private static final LocalDate START = LocalDate.parse("2026-11-10");
    private static final LocalDate END = LocalDate.parse("2026-11-12");

    @Mock
    private EquipmentRepository equipment;

    @Mock
    private KitRepository kits;

    @Mock
    private PreReservationRepository preReservations;

    @InjectMocks
    private AvailabilityService service;

    @Test
    void checksInclusiveDateOverlapsAndEquipmentPhysicalState() {
        Equipment available = equipment("EQ-001", "Cámara", LocationStatus.IN_DEPOT, TechnicalStatus.OPTIMAL);
        Equipment rentedInRange = equipment("EQ-002", "Óptica", LocationStatus.IN_DEPOT, TechnicalStatus.OPTIMAL);
        Equipment inWorkshop = equipment("EQ-003", "Micrófono", LocationStatus.IN_WORKSHOP, TechnicalStatus.OPTIMAL);
        Equipment underReview = equipment("EQ-004", "Luz", LocationStatus.IN_DEPOT, TechnicalStatus.UNDER_TECHNICAL_REVIEW);
        List<Equipment> requested = List.of(available, rentedInRange, inWorkshop, underReview);
        when(equipment.findAllById(Set.copyOf(requested.stream().map(Equipment::getId).toList())))
            .thenReturn(requested);
        when(preReservations.findActiveRentalEquipmentIds(
            START,
            END,
            requested.stream().map(Equipment::getId).toList()
        )).thenReturn(List.of(rentedInRange.getId()));
        when(preReservations.findConflictingPreReservationEquipmentIds(
            START,
            END,
            requested.stream().map(Equipment::getId).toList(),
            new UUID(0L, 0L),
            PreReservationStatus.RECHAZADA
        )).thenReturn(List.of(underReview.getId()));

        AvailabilityResponse response = service.check(new AvailabilityRequest(
            START,
            END,
            requested.stream()
                .map(item -> new Item(InventoryItemType.EQUIPMENT, item.getId()))
                .toList()
        ));

        assertEquals(4, response.items().size());
        assertTrue(response.items().get(0).available());
        assertFalse(response.items().get(1).available());
        assertTrue(response.items().get(1).issues().get(0).reasons().contains("Alquilado en el rango solicitado."));
        assertFalse(response.items().get(2).available());
        assertTrue(response.items().get(2).issues().get(0).reasons().contains("En Taller"));
        assertFalse(response.items().get(3).available());
        assertTrue(response.items().get(3).issues().get(0).reasons().contains("En Revisión Técnica"));
        assertTrue(response.items().get(3).issues().get(0).reasons()
            .contains("Tiene otra pre-reserva no rechazada en el rango solicitado."));
    }

    @Test
    void kitIsUnavailableWhenAnyComponentIsUnavailableInTheRequestedRange() {
        Equipment available = equipment("EQ-010", "Cámara", LocationStatus.IN_DEPOT, TechnicalStatus.OPTIMAL);
        Equipment conflicting = equipment("EQ-011", "Óptica", LocationStatus.IN_DEPOT, TechnicalStatus.OPTIMAL);
        Kit kit = new Kit("KIT-001", "Kit de cámara", new BigDecimal("1000.00"));
        ReflectionTestUtils.setField(kit, "id", UUID.randomUUID());
        kit.getComponents().add(new KitComponent(kit, available));
        kit.getComponents().add(new KitComponent(kit, conflicting));
        when(kits.findDetailedByIdIn(Set.of(kit.getId()))).thenReturn(List.of(kit));
        when(equipment.findAllById(Set.of(available.getId(), conflicting.getId())))
            .thenReturn(List.of(available, conflicting));
        when(preReservations.findActiveRentalEquipmentIds(
            START,
            END,
            List.of(available.getId(), conflicting.getId())
        )).thenReturn(List.of());
        when(preReservations.findConflictingPreReservationEquipmentIds(
            START,
            END,
            List.of(available.getId(), conflicting.getId()),
            new UUID(0L, 0L),
            PreReservationStatus.RECHAZADA
        )).thenReturn(List.of(conflicting.getId()));

        AvailabilityResponse response = service.check(new AvailabilityRequest(
            START,
            END,
            List.of(new Item(InventoryItemType.KIT, kit.getId()))
        ));

        AvailabilityResponse.ItemAvailability result = response.items().get(0);
        assertFalse(result.available());
        assertEquals(1, result.issues().size());
        assertEquals(conflicting.getId(), result.issues().get(0).itemId());
        assertTrue(result.issues().get(0).reasons()
            .contains("Tiene otra pre-reserva no rechazada en el rango solicitado."));
    }

    @Test
    void reportsEmptyKitsUnavailable() {
        Kit kit = new Kit("KIT-EMPTY", "Kit vacío", BigDecimal.ZERO);
        ReflectionTestUtils.setField(kit, "id", UUID.randomUUID());
        when(kits.findDetailedByIdIn(Set.of(kit.getId()))).thenReturn(List.of(kit));

        AvailabilityResponse response = service.check(new AvailabilityRequest(
            START,
            END,
            List.of(new Item(InventoryItemType.KIT, kit.getId()))
        ));

        assertFalse(response.items().get(0).available());
        assertTrue(response.items().get(0).issues().get(0).reasons()
            .contains("El kit no tiene equipos asociados."));
    }

    @Test
    void rejectsInvertedDateRanges() {
        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.check(new AvailabilityRequest(
                END,
                START,
                List.of(new Item(InventoryItemType.EQUIPMENT, UUID.randomUUID()))
            ))
        );
        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void exposesSharedConflictIdsForPreReservationDecisions() {
        UUID equipmentId = UUID.randomUUID();
        when(preReservations.findActiveRentalEquipmentIds(START, END, List.of(equipmentId)))
            .thenReturn(List.of(equipmentId));
        UUID excludeId = UUID.randomUUID();
        when(preReservations.findConflictingPreReservationEquipmentIds(
            START,
            END,
            List.of(equipmentId),
            excludeId,
            PreReservationStatus.RECHAZADA
        )).thenReturn(List.of());
        when(equipment.findAllById(List.of(equipmentId))).thenReturn(List.of());

        assertEquals(
            Set.of(equipmentId),
            service.conflictingEquipmentIds(START, END, List.of(equipmentId), excludeId)
        );
        verify(preReservations).findActiveRentalEquipmentIds(START, END, List.of(equipmentId));
    }

    private Equipment equipment(
        String code,
        String name,
        LocationStatus locationStatus,
        TechnicalStatus technicalStatus
    ) {
        Equipment equipment = new Equipment(code, name, "Cámaras", BigDecimal.ONE, null);
        ReflectionTestUtils.setField(equipment, "id", UUID.randomUUID());
        equipment.setLocationStatus(locationStatus);
        equipment.setTechnicalStatus(technicalStatus);
        return equipment;
    }
}
