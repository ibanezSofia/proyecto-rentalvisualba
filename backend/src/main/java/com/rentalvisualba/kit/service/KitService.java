package com.rentalvisualba.kit.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.kit.dto.KitRequests;
import com.rentalvisualba.kit.dto.KitResponse;
import com.rentalvisualba.kit.entity.Kit;
import com.rentalvisualba.kit.entity.KitComponent;
import com.rentalvisualba.kit.repository.KitRepository;
import com.rentalvisualba.rental.repository.RentalItemRepository;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class KitService {
    private final KitRepository kits;
    private final EquipmentRepository equipment;
    private final RentalItemRepository rentals;
    private final AuditEventService audit;

    public KitService(
        KitRepository kits,
        EquipmentRepository equipment,
        RentalItemRepository rentals,
        AuditEventService audit
    ) {
        this.kits = kits;
        this.equipment = equipment;
        this.rentals = rentals;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<KitResponse> list() {
        Set<UUID> activeRented = activeRentedEquipmentIds();
        return kits.findAll().stream().map(k -> KitResponse.from(k, activeRented)).toList();
    }

    @Transactional(readOnly = true)
    public KitResponse get(UUID id) {
        return KitResponse.from(find(id), activeRentedEquipmentIds());
    }

    @Transactional
    public KitResponse create(KitRequests.Create request) {
        Set<UUID> activeRented = activeRentedEquipmentIds();
        List<Equipment> components = resolveComponents(request.componentEquipmentIds(), Set.of(), activeRented);
        Kit kit = new Kit(code(), request.name().trim(), request.dailyPrice());
        replace(kit, components);
        Kit saved = kits.save(kit);
        audit.record(currentActor(), "KIT_CREATED", "Kit", saved.getId());
        return KitResponse.from(saved, activeRented);
    }

    @Transactional
    public KitResponse update(UUID id, KitRequests.Update request) {
        Kit kit = find(id);
        Set<UUID> activeRented = activeRentedEquipmentIds();
        ensureEditable(kit, activeRented);
        if (kit.getVersion() != request.version()) {
            conflict("La versión del kit está desactualizada.");
        }
        Set<UUID> existingComponents = kit.getComponents().stream()
            .map(component -> component.getEquipment().getId())
            .collect(Collectors.toSet());
        List<Equipment> components = resolveComponents(
            request.componentEquipmentIds(), existingComponents, activeRented);
        kit.setName(request.name().trim());
        kit.setDailyPrice(request.dailyPrice());
        replace(kit, components);
        Kit saved = kits.save(kit);
        audit.record(currentActor(), "KIT_UPDATED", "Kit", id);
        return KitResponse.from(saved, activeRented);
    }

    @Transactional
    public void delete(UUID id) {
        Kit kit = find(id);
        ensureEditable(kit, activeRentedEquipmentIds());
        kits.delete(kit);
        audit.record(currentActor(), "KIT_DELETED", "Kit", id);
    }

    private List<Equipment> resolveComponents(
        List<UUID> ids,
        Set<UUID> existingComponents,
        Set<UUID> activeRented
    ) {
        if (ids == null || ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El kit debe incluir al menos un equipo.");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            conflict("Un equipo no puede repetirse en un kit.");
        }

        List<Equipment> values = equipment.findAllById(ids);
        if (values.size() != ids.size()) {
            conflict("Uno o más equipos no existen.");
        }

        List<String> unavailable = values.stream()
            .filter(component -> !existingComponents.contains(component.getId()))
            .map(component -> unavailabilityReason(component, activeRented))
            .filter(Objects::nonNull)
            .toList();
        if (!unavailable.isEmpty()) {
            conflict("El kit solo puede incorporar equipos disponibles: " + String.join("; ", unavailable));
        }
        return values;
    }

    private String unavailabilityReason(Equipment equipment, Set<UUID> activeRented) {
        if (activeRented.contains(equipment.getId())
            || equipment.getLocationStatus() == LocationStatus.RENTED) {
            return equipment.getEquipmentCode() + " está alquilado o comprometido";
        }
        if (equipment.getLocationStatus() != LocationStatus.IN_DEPOT) {
            return equipment.getEquipmentCode() + " no está en depósito";
        }
        if (equipment.getTechnicalStatus() != TechnicalStatus.OPTIMAL) {
            return equipment.getEquipmentCode() + " no está en estado técnico óptimo";
        }
        return null;
    }

    private void ensureEditable(Kit kit, Set<UUID> activeRented) {
        boolean rented = kit.getComponents().stream().anyMatch(component ->
            activeRented.contains(component.getEquipment().getId())
                || component.getEquipment().getLocationStatus() == LocationStatus.RENTED);
        if (rented) {
            conflict("El kit tiene componentes alquilados y no se puede modificar.");
        }
    }

    private void replace(Kit kit, List<Equipment> values) {
        if (kit.getId() == null) {
            kits.saveAndFlush(kit);
        }
        kit.replaceComponents(values.stream()
            .map(component -> new KitComponent(kit, component))
            .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    private Kit find(UUID id) {
        return kits.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kit no encontrado."));
    }

    private void conflict(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private String code() {
        return String.format("KIT-%03d", kits.nextCodeNumber());
    }

    private Set<UUID> activeRentedEquipmentIds() {
        return new HashSet<>(rentals.findActiveRentedEquipmentIds());
    }

    private UUID currentActor() {
        return audit.currentActorId();
    }
}
