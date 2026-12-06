package com.rentalvisualba.returnoperation.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.location.entity.LocationZone;
import com.rentalvisualba.location.repository.LocationZoneRepository;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalItemRepository;
import com.rentalvisualba.rental.service.LateFeeCalculator;
import com.rentalvisualba.returnoperation.dto.ReturnRequests;
import com.rentalvisualba.returnoperation.dto.ReturnResponses;
import com.rentalvisualba.returnoperation.entity.ReturnOperation;
import com.rentalvisualba.returnoperation.repository.ReturnOperationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReturnService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Set<RentalStatus> ONGOING_STATUSES = Set.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA);

    private final RentalItemRepository rentalItems;
    private final ReturnOperationRepository returns;
    private final LocationZoneRepository zones;
    private final AuditEventService audit;
    private final LateFeeCalculator lateFees;

    public ReturnService(
            RentalItemRepository rentalItems,
            ReturnOperationRepository returns,
            LocationZoneRepository zones,
            AuditEventService audit,
            LateFeeCalculator lateFees) {
        this.rentalItems = rentalItems;
        this.returns = returns;
        this.zones = zones;
        this.audit = audit;
        this.lateFees = lateFees;
    }

    @Transactional(readOnly = true)
    public List<ReturnResponses.Assigned> assigned() {
        return returns.findPendingReturns(List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA)).stream()
                .map(ReturnResponses.Assigned::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnResponses.CalendarEvent> calendar(UUID equipmentId) {
        List<ReturnResponses.CalendarEvent> events = new java.util.ArrayList<>();
        returns.findPendingReturnsByEquipmentId(equipmentId, List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA))
                .forEach(item -> events.add(ReturnResponses.CalendarEvent.due(item)));
        returns.findCalendarEventsByEquipmentId(equipmentId).stream()
                .map(ReturnResponses.CalendarEvent::from)
                .forEach(events::add);
        return events.stream()
                .sorted(java.util.Comparator.comparing(ReturnResponses.CalendarEvent::date).reversed())
                .toList();
    }

    @Transactional
    public ReturnResponses.CheckInResult checkIn(UUID returnId, ReturnRequests.CheckIn request) {
        RentalItem item = rentalItems.findById(returnId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Devolución no encontrada."));
        Rental rental = item.getRental();
        if (!ONGOING_STATUSES.contains(rental.getStatus())) {
            conflict("No hay una devolución pendiente para este equipo.");
        }
        if (returns.existsByRentalItemIdAndReceivedTrue(returnId)) {
            conflict("La devolución ya fue registrada.");
        }

        String observations = normalize(request.observations());
        if (!request.received()) {
            UUID actorId = audit.currentActorId();
            ReturnOperation operation = returns.saveAndFlush(new ReturnOperation(
                    item, item.getEquipment(), actorId, false, null, null, null,
                    null, null, null, observations, Instant.now()));
            audit.record(actorId, "RETURN_NOT_RECEIVED", "ReturnOperation", operation.getId());
            return ReturnResponses.CheckInResult.from(
                    operation, lateFees.calculate(rental, LocalDate.now(BUSINESS_ZONE)), false);
        }

        if (request.functioning() == null || request.accessoriesComplete() == null
                || request.newPhysicalDamage() == null || request.destinationStatus() == null
                || request.technicalStatus() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa el checklist y el destino del equipo.");
        }

        boolean allTrue = request.functioning() && request.accessoriesComplete() && !request.newPhysicalDamage();
        if (!allTrue && observations == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Las observaciones son obligatorias cuando el checklist tiene una respuesta negativa.");
        }

        Equipment equipment = item.getEquipment();
        LocationZone destinationZone = null;
        if (request.destinationStatus() == LocationStatus.IN_DEPOT) {
            if (!allTrue || request.technicalStatus() != TechnicalStatus.OPTIMAL) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Solo un equipo completo, sin daños y en estado óptimo puede volver al depósito.");
            }
            if (request.locationZoneId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona la zona de depósito.");
            }
            destinationZone = zones.findById(request.locationZoneId())
                    .filter(LocationZone::isActive)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "La zona seleccionada no está activa."));
            equipment.setLocationStatus(LocationStatus.IN_DEPOT);
        } else if (request.destinationStatus() == LocationStatus.IN_WORKSHOP) {
            if (observations == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el motivo de derivación al taller.");
            }
            if (request.technicalStatus() == TechnicalStatus.OPTIMAL) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Un equipo enviado al taller no puede quedar óptimo.");
            }
            equipment.setLocationStatus(LocationStatus.IN_WORKSHOP);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El destino debe ser depósito o taller.");
        }
        equipment.setTechnicalStatus(request.technicalStatus());
        if (destinationZone != null)
            equipment.setLocationZone(destinationZone);

        UUID actorId = audit.currentActorId();
        ReturnOperation operation = returns.saveAndFlush(new ReturnOperation(
                item,
                equipment,
                actorId,
                true,
                request.functioning(),
                request.accessoriesComplete(),
                request.newPhysicalDamage(),
                request.destinationStatus(),
                request.technicalStatus(),
                destinationZone,
                observations,
                Instant.now()));
        audit.record(actorId, "RETURN_CHECKED_IN", "ReturnOperation", operation.getId());

        boolean rentalCompleted = returns.countPendingByRentalId(rental.getId()) == 0;
        if (rentalCompleted) {
            LocalDate finalReturnDate = operation.getRecordedAt()
                    .atZone(BUSINESS_ZONE)
                    .toLocalDate();
            rental.assessLateFee(lateFees.calculate(rental, finalReturnDate));
            rental.complete();
            audit.record(actorId, "RENTAL_COMPLETED", "Rental", rental.getId());
        }

        BigDecimal lateFeeAmount = rentalCompleted
                ? rental.getLateFeeAmount()
                : lateFees.calculate(rental, LocalDate.now(BUSINESS_ZONE));
        return ReturnResponses.CheckInResult.from(operation, lateFeeAmount, rentalCompleted);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void conflict(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
