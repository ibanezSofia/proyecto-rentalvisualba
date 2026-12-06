package com.rentalvisualba.rental.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.rental.dto.RentalResponse;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import com.rentalvisualba.rental.dto.RentalRequests;
import com.rentalvisualba.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RentalService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final RentalRepository rentals;
    private final LateFeeCalculator lateFees;
    private final ClientRepository clients;
    private final EquipmentRepository equipment;
    private final AvailabilityService availability;
    private final AuditEventService audit;

    public RentalService(
        RentalRepository rentals,
        LateFeeCalculator lateFees,
        ClientRepository clients,
        EquipmentRepository equipment,
        AvailabilityService availability,
        AuditEventService audit
    ) {
        this.rentals = rentals;
        this.lateFees = lateFees;
        this.clients = clients;
        this.equipment = equipment;
        this.availability = availability;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> listActive() {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        return rentals.findDistinctByStatusInOrderByCreatedAtDesc(
            List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA)
        ).stream()
            .map(rental -> toResponse(rental, today))
            .toList();
    }

    @Transactional
    public RentalResponse create(RentalRequests.Create request) {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        if (request.startDate().isBefore(today)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de inicio no puede ser anterior a hoy."
            );
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de devolución no puede ser anterior a la fecha de inicio."
            );
        }

        List<UUID> equipmentIds = request.equipmentIds();
        Set<UUID> uniqueIds = new HashSet<>(equipmentIds);
        if (uniqueIds.size() != equipmentIds.size()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se puede repetir un equipo dentro del mismo alquiler."
            );
        }

        Client client = clients.findById(request.clientId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado."));
        Map<UUID, Equipment> equipmentById = equipment.findAllById(equipmentIds).stream()
            .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        List<Equipment> selectedEquipment = equipmentIds.stream()
            .map(id -> {
                Equipment item = equipmentById.get(id);
                if (item == null) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado: " + id);
                }
                return item;
            })
            .toList();

        Set<UUID> conflicts = availability.conflictingEquipmentIds(
            request.startDate(),
            request.endDate(),
            equipmentIds,
            null
        );
        if (!conflicts.isEmpty()) {
            List<String> codes = selectedEquipment.stream()
                .filter(item -> conflicts.contains(item.getId()))
                .map(Equipment::getEquipmentCode)
                .sorted()
                .toList();
            throw ApiException.conflict(
                "RENTAL_CONFLICT",
                "Hay equipos que no están disponibles en las fechas seleccionadas.",
                Map.of("equipmentCodes", codes)
            );
        }

        long days = ChronoUnit.DAYS.between(request.startDate(), request.endDate()) + 1;
        BigDecimal totalAmount = selectedEquipment.stream()
            .map(Equipment::getDailyPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .multiply(BigDecimal.valueOf(days));
        Rental rental = new Rental(
            client,
            null,
            RentalStatus.ACTIVE,
            request.startDate(),
            request.endDate(),
            totalAmount
        );
        for (Equipment item : selectedEquipment) {
            item.setLocationStatus(LocationStatus.RENTED);
            rental.addItem(new RentalItem(rental, item, item.getDailyPrice()));
        }

        Rental saved = rentals.save(rental);
        audit.record(audit.currentActorId(), "RENTAL_CREATED", "Rental", saved.getId());
        return toResponse(saved, today);
    }

    private RentalResponse toResponse(Rental rental, LocalDate today) {
        boolean overdue = rental.getEndDate().isBefore(today);
        return new RentalResponse(
            rental.getId(),
            rental.getClient().getDisplayName(),
            rental.getStartDate(),
            rental.getEndDate(),
            rental.getTotalAmount(),
            lateFees.calculate(rental, today),
            rental.getStatus(),
            overdue,
            overdue ? ChronoUnit.DAYS.between(rental.getEndDate(), today) : 0,
            rental.getItems().stream()
                .map(item -> new RentalResponse.EquipmentSummary(
                    item.getEquipment().getId(),
                    item.getEquipment().getEquipmentCode(),
                    item.getEquipment().getName()
                ))
                .toList()
        );
    }
}
