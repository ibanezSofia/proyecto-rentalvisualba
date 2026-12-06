package com.rentalvisualba.rental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.rental.dto.RentalResponse;
import com.rentalvisualba.rental.dto.RentalRequests;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import com.rentalvisualba.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class RentalServiceTest {
    private static final UUID CLIENT_ID = UUID.randomUUID();
    private static final UUID EQUIPMENT_ID = UUID.randomUUID();
    private static final UUID ACTOR_ID = UUID.randomUUID();

    private final RentalRepository rentals = org.mockito.Mockito.mock(RentalRepository.class);
    private final LateFeeCalculator lateFees = org.mockito.Mockito.mock(LateFeeCalculator.class);
    private final ClientRepository clients = org.mockito.Mockito.mock(ClientRepository.class);
    private final EquipmentRepository equipmentRepository = org.mockito.Mockito.mock(EquipmentRepository.class);
    private final AvailabilityService availability = org.mockito.Mockito.mock(AvailabilityService.class);
    private final AuditEventService audit = org.mockito.Mockito.mock(AuditEventService.class);
    private final Client client = org.mockito.Mockito.mock(Client.class);
    private final Equipment equipment = org.mockito.Mockito.mock(Equipment.class);
    private final RentalService service = new RentalService(
        rentals, lateFees, clients, equipmentRepository, availability, audit
    );

    @BeforeEach
    void prepare() {
        when(clients.findById(CLIENT_ID)).thenReturn(Optional.of(client));
        when(equipment.getId()).thenReturn(EQUIPMENT_ID);
        when(equipment.getEquipmentCode()).thenReturn("CAM-001");
        when(equipment.getName()).thenReturn("Cámara de prueba");
        when(equipment.getDailyPrice()).thenReturn(new BigDecimal("1250.00"));
        when(equipmentRepository.findAllById(List.of(EQUIPMENT_ID))).thenReturn(List.of(equipment));
        when(availability.conflictingEquipmentIds(
            any(LocalDate.class), any(LocalDate.class), anyList(), isNull()
        )).thenReturn(Set.of());
        when(audit.currentActorId()).thenReturn(ACTOR_ID);
        when(rentals.save(any(Rental.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(lateFees.calculate(any(Rental.class), any(LocalDate.class))).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void createsActiveRentalUsingCurrentPriceAndMarksEquipmentAsRented() {
        LocalDate start = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        RentalResponse response = service.create(new RentalRequests.Create(
            CLIENT_ID, start, start.plusDays(1), List.of(EQUIPMENT_ID)
        ));

        assertEquals(new BigDecimal("2500.00"), response.totalAmount());
        assertEquals(RentalStatus.ACTIVE, response.status());
        assertEquals("CAM-001", response.equipment().get(0).code());
        verify(equipment).setLocationStatus(LocationStatus.RENTED);
        verify(audit).record(ACTOR_ID, "RENTAL_CREATED", "Rental", response.id());
    }

    @Test
    void rejectsEquipmentThatIsUnavailableForTheRequestedPeriod() {
        when(availability.conflictingEquipmentIds(
            any(LocalDate.class), any(LocalDate.class), anyList(), isNull()
        ))
            .thenReturn(Set.of(EQUIPMENT_ID));

        ApiException error = assertThrows(ApiException.class, () -> service.create(
            new RentalRequests.Create(
                CLIENT_ID,
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
                List.of(EQUIPMENT_ID)
            )
        ));

        assertEquals("RENTAL_CONFLICT", error.code());
    }

    @Test
    void rejectsStartDateInThePast() {
        assertThrows(ResponseStatusException.class, () -> service.create(
            new RentalRequests.Create(
                CLIENT_ID,
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")).minusDays(1),
                LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")),
                List.of(EQUIPMENT_ID)
            )
        ));
    }
}
