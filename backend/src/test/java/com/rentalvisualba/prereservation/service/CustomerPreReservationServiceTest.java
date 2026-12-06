package com.rentalvisualba.prereservation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.prereservation.dto.CustomerPreReservationRequest;
import com.rentalvisualba.prereservation.dto.PreReservationResponse;
import com.rentalvisualba.prereservation.entity.PreReservation;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import com.rentalvisualba.prereservation.repository.PreReservationRepository;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CustomerPreReservationServiceTest {
    @Mock
    private PreReservationRepository preReservations;

    @Mock
    private ClientRepository clients;

    @Mock
    private EquipmentRepository equipment;

    @Mock
    private AuditEventService audit;

    @Mock
    private AvailabilityService availability;

    @Mock
    private RentalRepository rentals;

    @InjectMocks
    private PreReservationService service;

    @Test
    void createsAuthenticatedRequestForSessionClientWithServerCalculatedTotal() {
        UUID clientId = UUID.randomUUID();
        UUID equipmentId = UUID.randomUUID();
        Client client = new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null);
        ReflectionTestUtils.setField(client, "id", clientId);
        Equipment selectedEquipment = new Equipment(
            "EQ-001",
            "Cámara",
            "Cámaras",
            new BigDecimal("125.50"),
            null
        );
        ReflectionTestUtils.setField(selectedEquipment, "id", equipmentId);

        when(clients.findById(clientId)).thenReturn(Optional.of(client));
        when(equipment.findAllById(List.of(equipmentId))).thenReturn(List.of(selectedEquipment));
        when(availability.conflictingEquipmentIds(
            LocalDate.parse("2026-11-10"),
            LocalDate.parse("2026-11-12"),
            List.of(equipmentId),
            null
        )).thenReturn(java.util.Set.of());
        when(preReservations.save(any(PreReservation.class))).thenAnswer(invocation -> {
            PreReservation saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        PreReservationResponse response = service.createForCustomer(
            clientId,
            new CustomerPreReservationRequest(
                LocalDate.parse("2026-11-10"),
                LocalDate.parse("2026-11-12"),
                List.of(equipmentId)
            )
        );

        assertEquals(clientId, response.clientId());
        assertEquals(PreReservationStatus.PENDIENTE, response.status());
        assertEquals(new BigDecimal("376.50"), response.totalAmount());
        assertEquals(List.of(equipmentId), response.equipment().stream().map(item -> item.id()).toList());
        ArgumentCaptor<PreReservation> saved = ArgumentCaptor.forClass(PreReservation.class);
        verify(preReservations).save(saved.capture());
        assertEquals(clientId, saved.getValue().getClient().getId());
        verify(clients).findById(clientId);
        verify(audit).recordPublic("PRE_RESERVATION_CREATED", "PreReservation", response.id());
    }
}
