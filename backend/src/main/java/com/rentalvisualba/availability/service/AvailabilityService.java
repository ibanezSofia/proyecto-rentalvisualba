package com.rentalvisualba.availability.service;

import com.rentalvisualba.availability.dto.AvailabilityRequest;
import com.rentalvisualba.availability.dto.AvailabilityResponse;
import com.rentalvisualba.availability.dto.AvailabilityResponse.EquipmentIssue;
import com.rentalvisualba.availability.dto.AvailabilityResponse.ItemAvailability;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
public class AvailabilityService {
    private static final UUID NO_EXCLUSION = new UUID(0L, 0L);

    private final EquipmentRepository equipment;
    private final KitRepository kits;
    private final PreReservationRepository preReservations;

    public AvailabilityService(
        EquipmentRepository equipment,
        KitRepository kits,
        PreReservationRepository preReservations
    ) {
        this.equipment = equipment;
        this.kits = kits;
        this.preReservations = preReservations;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse check(AvailabilityRequest request) {
        validateDates(request.startDate(), request.endDate());

        Set<String> uniqueItems = new HashSet<>();
        for (AvailabilityRequest.Item item : request.items()) {
            if (!uniqueItems.add(item.itemType() + ":" + item.itemId())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede repetir un artículo en la consulta de disponibilidad."
                );
            }
        }

        Map<UUID, Equipment> selectedEquipment = new LinkedHashMap<>();
        Map<UUID, Kit> selectedKits = new LinkedHashMap<>();
        for (AvailabilityRequest.Item item : request.items()) {
            if (item.itemType() == InventoryItemType.EQUIPMENT) {
                selectedEquipment.put(item.itemId(), null);
            } else {
                selectedKits.put(item.itemId(), null);
            }
        }

        loadRequestedEquipment(selectedEquipment);
        loadRequestedKits(selectedKits);

        Set<UUID> allEquipmentIds = new LinkedHashSet<>(selectedEquipment.keySet());
        selectedKits.values().stream()
            .flatMap(kit -> kit.getComponents().stream())
            .map(component -> component.getEquipment().getId())
            .forEach(allEquipmentIds::add);

        Map<UUID, Equipment> allEquipment = equipment.findAllById(allEquipmentIds).stream()
            .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        for (UUID id : allEquipmentIds) {
            if (!allEquipment.containsKey(id)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado: " + id);
            }
        }

        Map<UUID, List<String>> reservationIssues = findReservationIssues(
            request.startDate(),
            request.endDate(),
            allEquipmentIds
        );
        List<ItemAvailability> results = request.items().stream()
            .map(item -> item.itemType() == InventoryItemType.EQUIPMENT
                ? equipmentAvailability(item.itemId(), allEquipment.get(item.itemId()), reservationIssues)
                : kitAvailability(selectedKits.get(item.itemId()), reservationIssues))
            .toList();

        return new AvailabilityResponse(request.startDate(), request.endDate(), results);
    }

    @Transactional(readOnly = true)
    public Set<UUID> conflictingEquipmentIds(
        LocalDate startDate,
        LocalDate endDate,
        List<UUID> equipmentIds,
        UUID excludePreReservationId
    ) {
        validateDates(startDate, endDate);
        if (equipmentIds.isEmpty()) {
            return Set.of();
        }
        Map<UUID, List<String>> issues = findReservationIssues(
            startDate,
            endDate,
            new LinkedHashSet<>(equipmentIds),
            excludePreReservationId
        );
        Set<UUID> conflicts = new HashSet<>(issues.keySet());
        for (Equipment item : equipment.findAllById(equipmentIds)) {
            if (item.getLocationStatus() != LocationStatus.IN_DEPOT
                || item.getTechnicalStatus() != TechnicalStatus.OPTIMAL) {
                conflicts.add(item.getId());
            }
        }
        return Set.copyOf(conflicts);
    }

    private void loadRequestedEquipment(Map<UUID, Equipment> requested) {
        if (requested.isEmpty()) {
            return;
        }
        Map<UUID, Equipment> found = equipment.findAllById(requested.keySet()).stream()
            .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        for (UUID id : requested.keySet()) {
            Equipment item = found.get(id);
            if (item == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado: " + id);
            }
            requested.put(id, item);
        }
    }

    private void loadRequestedKits(Map<UUID, Kit> requested) {
        if (requested.isEmpty()) {
            return;
        }
        Map<UUID, Kit> found = kits.findDetailedByIdIn(requested.keySet()).stream()
            .collect(Collectors.toMap(Kit::getId, Function.identity()));
        for (UUID id : requested.keySet()) {
            Kit kit = found.get(id);
            if (kit == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Kit no encontrado: " + id);
            }
            requested.put(id, kit);
        }
    }

    private ItemAvailability equipmentAvailability(
        UUID itemId,
        Equipment item,
        Map<UUID, List<String>> reservationIssues
    ) {
        EquipmentIssue issue = equipmentIssue(item, reservationIssues.getOrDefault(itemId, List.of()));
        List<EquipmentIssue> issues = issue.reasons().isEmpty() ? List.of() : List.of(issue);
        return new ItemAvailability(
            item.getId(),
            InventoryItemType.EQUIPMENT,
            item.getEquipmentCode(),
            item.getName(),
            issues.isEmpty(),
            issues
        );
    }

    private ItemAvailability kitAvailability(
        Kit kit,
        Map<UUID, List<String>> reservationIssues
    ) {
        List<EquipmentIssue> issues = kit.getComponents().stream()
            .map(KitComponent::getEquipment)
            .map(component -> equipmentIssue(
                component,
                reservationIssues.getOrDefault(component.getId(), List.of())
            ))
            .filter(issue -> !issue.reasons().isEmpty())
            .toList();
        if (kit.getComponents().isEmpty()) {
            issues = List.of(new EquipmentIssue(
                kit.getId(),
                kit.getKitCode(),
                kit.getName(),
                List.of("El kit no tiene equipos asociados.")
            ));
        }
        return new ItemAvailability(
            kit.getId(),
            InventoryItemType.KIT,
            kit.getKitCode(),
            kit.getName(),
            issues.isEmpty(),
            issues
        );
    }

    private EquipmentIssue equipmentIssue(Equipment item, List<String> reservationIssues) {
        List<String> reasons = new ArrayList<>();
        if (item.getLocationStatus() != LocationStatus.IN_DEPOT) {
            reasons.add(item.getLocationStatus().getLabel());
        }
        if (item.getTechnicalStatus() != TechnicalStatus.OPTIMAL) {
            reasons.add(item.getTechnicalStatus().getLabel());
        }
        reasons.addAll(reservationIssues);
        return new EquipmentIssue(item.getId(), item.getEquipmentCode(), item.getName(), reasons);
    }

    private Map<UUID, List<String>> findReservationIssues(
        LocalDate startDate,
        LocalDate endDate,
        Set<UUID> equipmentIds
    ) {
        return findReservationIssues(startDate, endDate, equipmentIds, NO_EXCLUSION);
    }

    private Map<UUID, List<String>> findReservationIssues(
        LocalDate startDate,
        LocalDate endDate,
        Set<UUID> equipmentIds,
        UUID excludePreReservationId
    ) {
        if (equipmentIds.isEmpty()) {
            return Map.of();
        }

        List<UUID> ids = List.copyOf(equipmentIds);
        Set<UUID> rented = new HashSet<>(preReservations.findActiveRentalEquipmentIds(
            startDate,
            endDate,
            ids
        ));
        Set<UUID> preReserved = new HashSet<>(
            preReservations.findConflictingPreReservationEquipmentIds(
                startDate,
                endDate,
                ids,
                excludePreReservationId == null ? NO_EXCLUSION : excludePreReservationId,
                PreReservationStatus.RECHAZADA
            )
        );
        Map<UUID, List<String>> issues = new LinkedHashMap<>();
        for (UUID id : rented) {
            issues.computeIfAbsent(id, ignored -> new ArrayList<>())
                .add("Alquilado en el rango solicitado.");
        }
        for (UUID id : preReserved) {
            issues.computeIfAbsent(id, ignored -> new ArrayList<>())
                .add("Tiene otra pre-reserva no rechazada en el rango solicitado.");
        }
        return issues;
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de fin no puede ser anterior a la fecha de inicio."
            );
        }
    }
}
