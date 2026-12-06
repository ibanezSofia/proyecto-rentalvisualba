package com.rentalvisualba.prereservation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.prereservation.entity.PreReservation;
import com.rentalvisualba.prereservation.entity.PreReservationItem;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import com.rentalvisualba.prereservation.repository.PreReservationRepository;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PreReservationCheckoutServiceTest {
    @Mock
    private PreReservationRepository preReservations;

    @Mock
    private ClientRepository clients;

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private AuditEventService audit;

    @Mock
    private AvailabilityService availability;

    @Mock
    private RentalRepository rentals;

    @InjectMocks
    private PreReservationService service;

    @Test
    void checkOutCreatesActiveRentalAndMarksEquipmentAsRented() {
        UUID reservationId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        UUID equipmentId = UUID.randomUUID();
        UUID rentalId = UUID.randomUUID();
        Client client = new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null);
        ReflectionTestUtils.setField(client, "id", clientId);
        Equipment selectedEquipment = new Equipment(
            "EQ-001",
            "Cámara",
            "Cámaras",
            new BigDecimal("25.00"),
            null
        );
        ReflectionTestUtils.setField(selectedEquipment, "id", equipmentId);
        PreReservation reservation = reservation(
            reservationId,
            client,
            selectedEquipment,
            PreReservationStatus.AUTORIZADA
        );
        Rental returnedRental = new Rental(
            client,
            reservation,
            RentalStatus.ACTIVE,
            reservation.getStartDate(),
            reservation.getEndDate(),
            reservation.getTotalAmount()
        );
        ReflectionTestUtils.setField(returnedRental, "id", rentalId);

        when(preReservations.findByIdForUpdate(reservationId)).thenReturn(Optional.of(reservation));
        when(availability.conflictingEquipmentIds(
            reservation.getStartDate(),
            reservation.getEndDate(),
            List.of(equipmentId),
            reservationId
        )).thenReturn(Set.of());
        when(rentals.findByPreReservationId(reservationId))
            .thenReturn(Optional.empty(), Optional.of(returnedRental));
        when(rentals.save(any(Rental.class))).thenAnswer(invocation -> {
            Rental saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", rentalId);
            return saved;
        });
        when(audit.currentActorId()).thenReturn(UUID.randomUUID());

        var response = service.checkOut(reservationId);

        ArgumentCaptor<Rental> savedRental = ArgumentCaptor.forClass(Rental.class);
        verify(rentals).save(savedRental.capture());
        assertEquals(RentalStatus.ACTIVE, savedRental.getValue().getStatus());
        assertEquals(reservation, savedRental.getValue().getPreReservation());
        assertEquals(1, savedRental.getValue().getItems().size());
        assertEquals(LocationStatus.RENTED, selectedEquipment.getLocationStatus());
        assertEquals(rentalId, response.rentalId());
        verify(audit).record(any(), org.mockito.ArgumentMatchers.eq("RENTAL_CHECKED_OUT"),
            org.mockito.ArgumentMatchers.eq("Rental"), org.mockito.ArgumentMatchers.eq(rentalId));
    }

    @Test
    void checkOutRejectsPreReservationThatIsNotAuthorized() {
        UUID reservationId = UUID.randomUUID();
        PreReservation reservation = reservation(
            reservationId,
            new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null),
            new Equipment("EQ-001", "Cámara", "Cámaras", BigDecimal.TEN, null),
            PreReservationStatus.PENDIENTE
        );
        when(preReservations.findByIdForUpdate(reservationId)).thenReturn(Optional.of(reservation));

        assertThrows(ResponseStatusException.class, () -> service.checkOut(reservationId));

        verify(rentals, never()).save(any(Rental.class));
        verify(rentals, never()).findByPreReservationId(reservationId);
    }

    @Test
    void checkOutRejectsDuplicateRentalForReservation() {
        UUID reservationId = UUID.randomUUID();
        Client client = new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null);
        PreReservation reservation = reservation(
            reservationId,
            client,
            new Equipment("EQ-001", "Cámara", "Cámaras", BigDecimal.TEN, null),
            PreReservationStatus.AUTORIZADA
        );
        Rental existing = new Rental(
            client,
            reservation,
            RentalStatus.ACTIVE,
            reservation.getStartDate(),
            reservation.getEndDate(),
            reservation.getTotalAmount()
        );
        when(preReservations.findByIdForUpdate(reservationId)).thenReturn(Optional.of(reservation));
        when(rentals.findByPreReservationId(reservationId)).thenReturn(Optional.of(existing));

        assertThrows(ResponseStatusException.class, () -> service.checkOut(reservationId));

        verify(rentals, never()).save(any(Rental.class));
    }

    private PreReservation reservation(
        UUID id,
        Client client,
        Equipment item,
        PreReservationStatus status
    ) {
        PreReservation reservation = new PreReservation(
            client,
            status,
            LocalDate.of(2026, 11, 10),
            LocalDate.of(2026, 11, 12),
            new BigDecimal("75.00")
        );
        ReflectionTestUtils.setField(reservation, "id", id);
        reservation.getItems().add(new PreReservationItem(reservation, item, new BigDecimal("25.00")));
        return reservation;
    }
}
