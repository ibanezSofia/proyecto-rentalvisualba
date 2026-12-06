package com.rentalvisualba.prereservation.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.prereservation.dto.CustomerPreReservationRequest;
import com.rentalvisualba.prereservation.dto.PreReservationRequests;
import com.rentalvisualba.prereservation.dto.PreReservationResponse;
import com.rentalvisualba.prereservation.entity.PreReservation;
import com.rentalvisualba.prereservation.entity.PreReservationItem;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import com.rentalvisualba.prereservation.repository.PreReservationRepository;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import com.rentalvisualba.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PreReservationService {
    private final PreReservationRepository preReservations;
    private final ClientRepository clients;
    private final EquipmentRepository equipment;
    private final AuditEventService audit;
    private final AvailabilityService availability;
    private final RentalRepository rentals;

    public PreReservationService(
        PreReservationRepository preReservations,
        ClientRepository clients,
        EquipmentRepository equipment,
        AuditEventService audit,
        AvailabilityService availability,
        RentalRepository rentals
    ) {
        this.preReservations = preReservations;
        this.clients = clients;
        this.equipment = equipment;
        this.audit = audit;
        this.availability = availability;
        this.rentals = rentals;
    }

    @Transactional(readOnly = true)
    public List<PreReservationResponse> list() {
        return preReservations.findAllByOrderByCreatedAtDesc().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public PreReservationResponse create(PreReservationRequests.Create request) {
        validateDates(request.startDate(), request.endDate());
        Client client = findClient(request.clientId());
        List<Equipment> selectedEquipment = findEquipment(request.equipmentIds());

        PreReservation preReservation = new PreReservation(
            client,
            PreReservationStatus.PENDIENTE,
            request.startDate(),
            request.endDate(),
            request.totalAmount()
        );
        syncItems(preReservation, selectedEquipment);
        PreReservation saved = preReservations.save(preReservation);

        UUID actorId = audit.currentActorId();
        audit.record(actorId, "PRE_RESERVATION_CREATED", "PreReservation", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public PreReservationResponse createForCustomer(
        UUID clientId,
        CustomerPreReservationRequest request
    ) {
        validateDates(request.startDate(), request.endDate());
        Client client = findClient(clientId);
        return persistRequest(
            client,
            request.startDate(),
            request.endDate(),
            findEquipment(request.equipmentIds())
        );
    }

    private PreReservationResponse persistRequest(
        Client client,
        LocalDate startDate,
        LocalDate endDate,
        List<Equipment> selectedEquipment
    ) {
        Set<UUID> conflicts = availability.conflictingEquipmentIds(
            startDate,
            endDate,
            selectedEquipment.stream().map(Equipment::getId).toList(),
            null
        );
        if (!conflicts.isEmpty()) {
            List<String> codes = equipment.findAllById(conflicts).stream()
                .map(Equipment::getEquipmentCode)
                .sorted()
                .toList();
            throw ApiException.conflict(
                "PRE_RESERVATION_CONFLICT",
                "Los equipos seleccionados no están disponibles en las fechas solicitadas.",
                Map.of("equipmentCodes", codes)
            );
        }

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        BigDecimal totalAmount = selectedEquipment.stream()
            .map(Equipment::getDailyPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .multiply(BigDecimal.valueOf(days));
        PreReservation preReservation = new PreReservation(
            client,
            PreReservationStatus.PENDIENTE,
            startDate,
            endDate,
            totalAmount
        );
        syncItems(preReservation, selectedEquipment);
        PreReservation saved = preReservations.save(preReservation);
        audit.recordPublic("PRE_RESERVATION_CREATED", "PreReservation", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public PreReservationResponse update(UUID id, PreReservationRequests.Update request) {
        validateDates(request.startDate(), request.endDate());
        PreReservation preReservation = findPreReservationForUpdate(id);
        ensurePending(preReservation);
        Client client = findClient(request.clientId());
        List<Equipment> selectedEquipment = findEquipment(request.equipmentIds());

        preReservation.updateDetails(
            client,
            request.startDate(),
            request.endDate(),
            request.totalAmount()
        );
        syncItems(preReservation, selectedEquipment);

        UUID actorId = audit.currentActorId();
        audit.record(actorId, "PRE_RESERVATION_UPDATED", "PreReservation", preReservation.getId());
        return toResponse(preReservation);
    }

    @Transactional
    public PreReservationResponse decide(UUID id, PreReservationRequests.Decision request) {
        if (request.status() == PreReservationStatus.PENDIENTE) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La decision debe ser AUTORIZADA o RECHAZADA."
            );
        }

        PreReservation preReservation = findPreReservationForUpdate(id);
        ensurePending(preReservation);
        if (request.status() == PreReservationStatus.AUTORIZADA) {
            Set<UUID> conflicts = availability.conflictingEquipmentIds(
                preReservation.getStartDate(),
                preReservation.getEndDate(),
                equipmentIds(preReservation),
                preReservation.getId()
            );
            if (!conflicts.isEmpty()) {
                List<String> codes = equipment.findAllById(conflicts).stream()
                    .map(Equipment::getEquipmentCode)
                    .sorted()
                    .toList();
                throw ApiException.conflict(
                    "PRE_RESERVATION_CONFLICT",
                    "La pre-reserva tiene equipos no disponibles en las fechas solicitadas.",
                    Map.of("equipmentCodes", codes)
                );
            }
        }

        preReservation.decide(request.status());
        UUID actorId = audit.currentActorId();
        String action = request.status() == PreReservationStatus.AUTORIZADA
            ? "PRE_RESERVATION_AUTHORIZED"
            : "PRE_RESERVATION_REJECTED";
        audit.record(actorId, action, "PreReservation", preReservation.getId());
        return toResponse(preReservation);
    }

    @Transactional
    public PreReservationResponse checkOut(UUID id) {
        PreReservation preReservation = findPreReservationForUpdate(id);
        if (preReservation.getStatus() != PreReservationStatus.AUTORIZADA) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Solo se puede retirar una pre-reserva autorizada."
            );
        }
        if (rentals.findByPreReservationId(id).isPresent()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta pre-reserva ya tiene un alquiler generado."
            );
        }

        List<UUID> requestedEquipmentIds = equipmentIds(preReservation);
        Set<UUID> conflicts = availability.conflictingEquipmentIds(
            preReservation.getStartDate(),
            preReservation.getEndDate(),
            requestedEquipmentIds,
            preReservation.getId()
        );
        if (!conflicts.isEmpty()) {
            throw ApiException.conflict(
                "PRE_RESERVATION_CONFLICT",
                "Los equipos de la pre-reserva ya no están disponibles para el retiro.",
                Map.of("equipmentCodes", equipment.findAllById(conflicts).stream()
                    .map(Equipment::getEquipmentCode)
                    .sorted()
                    .toList())
            );
        }

        Rental rental = new Rental(
            preReservation.getClient(),
            preReservation,
            RentalStatus.ACTIVE,
            preReservation.getStartDate(),
            preReservation.getEndDate(),
            preReservation.getTotalAmount()
        );
        for (var item : preReservation.getItems()) {
            item.getEquipment().setLocationStatus(
                com.rentalvisualba.inventory.entity.LocationStatus.RENTED
            );
            rental.addItem(new RentalItem(rental, item.getEquipment(), item.getDailyPrice()));
        }
        Rental saved = rentals.save(rental);
        audit.record(audit.currentActorId(), "RENTAL_CHECKED_OUT", "Rental", saved.getId());
        return toResponse(preReservation);
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de fin no puede ser anterior a la fecha de inicio."
            );
        }
    }

    private Client findClient(UUID clientId) {
        return clients.findById(clientId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado."));
    }

    private PreReservation findPreReservationForUpdate(UUID id) {
        return preReservations.findByIdForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pre-reserva no encontrada."));
    }

    private void ensurePending(PreReservation preReservation) {
        if (preReservation.getStatus() != PreReservationStatus.PENDIENTE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Solo se pueden editar o decidir pre-reservas pendientes."
            );
        }
    }

    private List<Equipment> findEquipment(List<UUID> equipmentIds) {
        List<UUID> uniqueIds = equipmentIds.stream().distinct().toList();
        if (uniqueIds.size() != equipmentIds.size()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se puede repetir un equipo dentro de la misma pre-reserva."
            );
        }
        Map<UUID, Equipment> byId = equipment.findAllById(uniqueIds).stream()
            .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        return uniqueIds.stream()
            .map(equipmentId -> {
                Equipment found = byId.get(equipmentId);
                if (found == null) {
                    throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipo no encontrado: " + equipmentId
                    );
                }
                return found;
            })
            .toList();
    }

    private void syncItems(PreReservation preReservation, List<Equipment> selectedEquipment) {
        Map<UUID, PreReservationItem> existing = preReservation.getItems().stream()
            .collect(Collectors.toMap(
                item -> item.getEquipment().getId(),
                Function.identity(),
                (left, right) -> left,
                LinkedHashMap::new
            ));
        Set<UUID> requested = selectedEquipment.stream()
            .map(Equipment::getId)
            .collect(Collectors.toCollection(HashSet::new));

        preReservation.getItems().removeIf(
            item -> !requested.contains(item.getEquipment().getId())
        );
        for (Equipment itemEquipment : selectedEquipment) {
            PreReservationItem item = existing.get(itemEquipment.getId());
            if (item == null) {
                preReservation.getItems().add(
                    new PreReservationItem(preReservation, itemEquipment, itemEquipment.getDailyPrice())
                );
            } else {
                item.updateDailyPrice(itemEquipment.getDailyPrice());
            }
        }
    }

    private List<UUID> equipmentIds(PreReservation preReservation) {
        return preReservation.getItems().stream()
            .map(item -> item.getEquipment().getId())
            .toList();
    }

    private PreReservationResponse toResponse(PreReservation preReservation) {
        List<UUID> ids = equipmentIds(preReservation);
        Set<UUID> conflicts = availability.conflictingEquipmentIds(
            preReservation.getStartDate(),
            preReservation.getEndDate(),
            ids,
            preReservation.getId()
        );
        List<PreReservationResponse.EquipmentSummary> equipmentSummaries = preReservation.getItems().stream()
            .map(item -> new PreReservationResponse.EquipmentSummary(
                item.getEquipment().getId(),
                item.getEquipment().getEquipmentCode(),
                item.getEquipment().getName()
            ))
            .toList();

        return new PreReservationResponse(
            preReservation.getId(),
            preReservation.getClient().getId(),
            preReservation.getClient().getDisplayName(),
            preReservation.getClient().getEmail(),
            preReservation.getStartDate(),
            preReservation.getEndDate(),
            preReservation.getTotalAmount(),
            preReservation.getStatus(),
            conflicts.isEmpty() ? "OK" : "CONFLICTO",
            rentals.findByPreReservationId(preReservation.getId())
                .map(Rental::getId)
                .orElse(null),
            equipmentSummaries,
            preReservation.getCreatedAt(),
            preReservation.getUpdatedAt()
        );
    }
}
