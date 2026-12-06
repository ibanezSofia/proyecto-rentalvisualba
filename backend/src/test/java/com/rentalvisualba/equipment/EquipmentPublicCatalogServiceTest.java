package com.rentalvisualba.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.availability.dto.AvailabilityRequest;
import com.rentalvisualba.availability.dto.AvailabilityResponse;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.equipment.service.EquipmentService;
import com.rentalvisualba.inventory.entity.InventoryItemType;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.kit.repository.KitRepository;
import com.rentalvisualba.location.entity.LocationZone;
import com.rentalvisualba.location.repository.LocationZoneRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EquipmentPublicCatalogServiceTest {
    @Mock
    private EquipmentRepository equipment;

    @Mock
    private LocationZoneRepository zones;

    @Mock
    private KitRepository kits;

    @Mock
    private AuditEventService audit;

    @Mock
    private AvailabilityService availability;

    private EquipmentService service;

    @BeforeEach
    void setUp() {
        service = new EquipmentService(equipment, zones, kits, audit, availability);
    }

    @Test
    void dateSearchUsesAvailabilityEngineAndReturnsTheDateRangeStatus() {
        UUID equipmentId = UUID.randomUUID();
        Equipment camera = equipment(equipmentId, "EQ-001", "Cámara", LocationStatus.IN_DEPOT,
            TechnicalStatus.OPTIMAL);
        LocalDate startDate = LocalDate.of(2026, 11, 10);
        LocalDate endDate = LocalDate.of(2026, 11, 12);
        when(equipment.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(camera));
        when(availability.check(any(AvailabilityRequest.class))).thenReturn(new AvailabilityResponse(
            startDate,
            endDate,
            List.of(new AvailabilityResponse.ItemAvailability(
                equipmentId,
                InventoryItemType.EQUIPMENT,
                "EQ-001",
                "Cámara",
                false,
                List.of(new AvailabilityResponse.EquipmentIssue(
                    equipmentId,
                    "EQ-001",
                    "Cámara",
                    List.of("Tiene otra pre-reserva no rechazada en el rango solicitado.")
                ))
            ))
        ));

        var result = service.searchPublicCatalog("cam", "Cámaras", startDate, endDate, false);

        ArgumentCaptor<AvailabilityRequest> requestCaptor = ArgumentCaptor.forClass(AvailabilityRequest.class);
        verify(availability).check(requestCaptor.capture());
        assertEquals(startDate, requestCaptor.getValue().startDate());
        assertEquals(endDate, requestCaptor.getValue().endDate());
        assertEquals(equipmentId, requestCaptor.getValue().items().get(0).itemId());
        assertEquals(false, result.get(0).available());
        assertEquals(
            List.of("Tiene otra pre-reserva no rechazada en el rango solicitado."),
            result.get(0).availabilityReasons()
        );
    }

    @Test
    void availableOnlyFiltersUnavailableItemsAfterCheckingRequestedDates() {
        UUID equipmentId = UUID.randomUUID();
        Equipment camera = equipment(equipmentId, "EQ-001", "Cámara", LocationStatus.IN_DEPOT,
            TechnicalStatus.OPTIMAL);
        LocalDate date = LocalDate.of(2026, 11, 10);
        when(equipment.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(camera));
        when(availability.check(any(AvailabilityRequest.class))).thenReturn(new AvailabilityResponse(
            date,
            date,
            List.of(new AvailabilityResponse.ItemAvailability(
                equipmentId,
                InventoryItemType.EQUIPMENT,
                "EQ-001",
                "Cámara",
                false,
                List.of(new AvailabilityResponse.EquipmentIssue(
                    equipmentId,
                    "EQ-001",
                    "Cámara",
                    List.of("Alquilado en el rango solicitado.")
                ))
            ))
        ));

        var result = service.searchPublicCatalog(null, null, date, date, true);

        assertEquals(List.of(), result);
    }

    @Test
    void rejectsIncompleteDateRange() {
        assertThrows(
            ResponseStatusException.class,
            () -> service.searchPublicCatalog(null, null, LocalDate.now(), null, false)
        );
        verify(availability, never()).check(any(AvailabilityRequest.class));
    }

    @Test
    void rejectsReversedDateRangeEvenWhenNoItemsMatch() {
        assertThrows(
            ResponseStatusException.class,
            () -> service.searchPublicCatalog(
                null,
                null,
                LocalDate.of(2026, 11, 12),
                LocalDate.of(2026, 11, 10),
                false
            )
        );
        verify(equipment, never()).findAll(any(Specification.class), any(Sort.class));
        verify(availability, never()).check(any(AvailabilityRequest.class));
    }

    private Equipment equipment(
        UUID id,
        String code,
        String name,
        LocationStatus locationStatus,
        TechnicalStatus technicalStatus
    ) {
        Equipment item = new Equipment(
            code,
            name,
            "Cámaras",
            new BigDecimal("42000.00"),
            new LocationZone("Estante A1")
        );
        ReflectionTestUtils.setField(item, "id", id);
        ReflectionTestUtils.setField(item, "locationStatus", locationStatus);
        ReflectionTestUtils.setField(item, "technicalStatus", technicalStatus);
        return item;
    }
}
