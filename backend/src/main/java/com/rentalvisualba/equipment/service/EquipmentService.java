package com.rentalvisualba.equipment.service;
import com.rentalvisualba.availability.dto.AvailabilityRequest;
import com.rentalvisualba.availability.dto.AvailabilityResponse;
import com.rentalvisualba.availability.service.AvailabilityService;
import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.equipment.dto.*;
import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.InventoryItemType;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.kit.repository.KitRepository;
import com.rentalvisualba.location.entity.LocationZone;
import com.rentalvisualba.location.repository.LocationZoneRepository;
import com.rentalvisualba.shared.error.ApiException;
import com.rentalvisualba.shared.web.PageableSupport;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EquipmentService {
    private final EquipmentRepository equipment; private final LocationZoneRepository zones; private final KitRepository kits; private final AuditEventService audit;
    private final AvailabilityService availability;
    public EquipmentService(
        EquipmentRepository equipment,
        LocationZoneRepository zones,
        KitRepository kits,
        AuditEventService audit,
        AvailabilityService availability
    ) {
        this.equipment = equipment;
        this.zones = zones;
        this.kits = kits;
        this.audit = audit;
        this.availability = availability;
    }
    private static final int MAX_PAGE_SIZE = 100;
    private static final Map<String, String> SORTABLE = Map.of(
        "name", "name",
        "equipmentCode", "equipmentCode",
        "code", "equipmentCode",
        "dailyPrice", "dailyPrice"
    );

    @Transactional(readOnly = true)
    public Page<EquipmentResponse> list(EquipmentQuery query, Pageable pageable) {
        Specification<Equipment> spec = (root, criteriaQuery, cb) -> cb.conjunction();
        if (query.q() != null && !query.q().isBlank()) {
            String term = "%" + query.q().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteriaQuery, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), term),
                cb.like(cb.lower(root.get("equipmentCode")), term)
            ));
        }
        if (query.category() != null && !query.category().isBlank()) {
            String category = query.category().trim();
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("category"), category));
        }
        if (query.locationZoneId() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("locationZone").get("id"), query.locationZoneId()));
        }
        if (query.locationStatus() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("locationStatus"), query.locationStatus()));
        }
        if (query.technicalStatus() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("technicalStatus"), query.technicalStatus()));
        }
        if (query.available() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> query.available()
                ? cb.and(
                    cb.equal(root.get("locationStatus"), LocationStatus.IN_DEPOT),
                    cb.equal(root.get("technicalStatus"), com.rentalvisualba.inventory.entity.TechnicalStatus.OPTIMAL)
                )
                : cb.or(
                    cb.notEqual(root.get("locationStatus"), LocationStatus.IN_DEPOT),
                    cb.notEqual(root.get("technicalStatus"), com.rentalvisualba.inventory.entity.TechnicalStatus.OPTIMAL)
                ));
        }
        Pageable sanitized = PageableSupport.sanitize(pageable, SORTABLE, "name", MAX_PAGE_SIZE);
        return equipment.findAll(spec, sanitized).map(EquipmentResponse::from);
    }
    @Transactional(readOnly = true) public EquipmentResponse get(UUID id) { return EquipmentResponse.from(find(id)); }
    @Transactional(readOnly = true)
    public List<PublicEquipmentResponse> publicCatalog() {
        return equipment.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
            .map(PublicEquipmentResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CatalogEquipmentResponse> searchPublicCatalog(
        String query,
        String category,
        LocalDate startDate,
        LocalDate endDate,
        boolean availableOnly
    ) {
        if ((startDate == null) != (endDate == null)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Se deben indicar las dos fechas para consultar disponibilidad."
            );
        }
        if (startDate != null && endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de fin no puede ser anterior a la fecha de inicio."
            );
        }

        Specification<Equipment> spec = (root, criteriaQuery, cb) -> cb.conjunction();
        if (query != null && !query.isBlank()) {
            String term = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteriaQuery, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), term),
                cb.like(cb.lower(root.get("equipmentCode")), term)
            ));
        }
        if (category != null && !category.isBlank()) {
            String normalizedCategory = category.trim();
            spec = spec.and((root, criteriaQuery, cb) ->
                cb.equal(root.get("category"), normalizedCategory)
            );
        }

        List<Equipment> matches = equipment.findAll(
            spec,
            Sort.by(Sort.Direction.ASC, "name")
        );
        Map<UUID, AvailabilityResponse.ItemAvailability> dateAvailability = Map.of();
        if (startDate != null && !matches.isEmpty()) {
            AvailabilityResponse availabilityResponse = availability.check(new AvailabilityRequest(
                startDate,
                endDate,
                matches.stream()
                    .map(item -> new AvailabilityRequest.Item(InventoryItemType.EQUIPMENT, item.getId()))
                    .toList()
            ));
            dateAvailability = availabilityResponse.items().stream()
                .collect(java.util.stream.Collectors.toMap(
                    AvailabilityResponse.ItemAvailability::itemId,
                    item -> item
                ));
        }

        Map<UUID, AvailabilityResponse.ItemAvailability> finalDateAvailability = dateAvailability;
        return matches.stream()
            .map(item -> toCatalogResponse(item, finalDateAvailability.get(item.getId()), startDate, endDate))
            .filter(item -> !availableOnly || item.available())
            .toList();
    }

    private CatalogEquipmentResponse toCatalogResponse(
        Equipment item,
        AvailabilityResponse.ItemAvailability dateAvailability,
        LocalDate startDate,
        LocalDate endDate
    ) {
        boolean available;
        List<String> reasons;
        if (dateAvailability != null) {
            available = dateAvailability.available();
            reasons = dateAvailability.issues().stream()
                .flatMap(issue -> issue.reasons().stream())
                .distinct()
                .toList();
        } else {
            reasons = new ArrayList<>();
            if (item.getLocationStatus() != LocationStatus.IN_DEPOT) {
                reasons.add(item.getLocationStatus().getLabel());
            }
            if (item.getTechnicalStatus() != TechnicalStatus.OPTIMAL) {
                reasons.add(item.getTechnicalStatus().getLabel());
            }
            available = reasons.isEmpty();
        }
        return CatalogEquipmentResponse.from(item, available, reasons, startDate, endDate);
    }

    @Transactional public EquipmentResponse create(EquipmentRequests.Create r) {
        LocationZone zone = zone(r.locationZoneId()); Equipment e = new Equipment(code(), r.name().trim(), r.category().trim(), r.dailyPrice(), zone);
        Equipment saved = equipment.save(e); audit.record(currentActor(), "EQUIPMENT_CREATED", "Equipment", saved.getId()); return EquipmentResponse.from(saved);
    }
    @Transactional public EquipmentResponse update(UUID id, EquipmentRequests.Update r) {
        Equipment e = find(id); ensureEditable(e);
        if (e.getVersion() != r.version()) throw ApiException.conflict("OPTIMISTIC_VERSION_CONFLICT", "La versión del equipo está desactualizada.", Map.of("expectedVersion", e.getVersion(), "receivedVersion", r.version()));
        if (r.locationStatus() == LocationStatus.RENTED) throw ApiException.conflict("RENTED_STATUS_RESERVED", "Alquilado solo puede asignarlo la lógica de alquiler.");
        e.setName(r.name().trim()); e.setCategory(r.category().trim()); e.setDailyPrice(r.dailyPrice()); e.setLocationZone(zone(r.locationZoneId()));
        e.setLocationStatus(r.locationStatus()); e.setTechnicalStatus(r.technicalStatus());
        Equipment saved = equipment.save(e); audit.record(currentActor(), "EQUIPMENT_UPDATED", "Equipment", id); return EquipmentResponse.from(saved);
    }
    @Transactional public void delete(UUID id) {
        Equipment e = find(id); ensureEditable(e);
        var affected = kits.findByComponentsEquipmentId(id);
        if (!affected.isEmpty()) throw ApiException.conflict("EQUIPMENT_IN_USE_BY_KIT", "El equipo pertenece a kits.", Map.of("kitCodes", affected.stream().map(k -> k.getKitCode()).toList()));
        equipment.delete(e); audit.record(currentActor(), "EQUIPMENT_DELETED", "Equipment", id);
    }
    private Equipment find(UUID id) { return equipment.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado.")); }
    private LocationZone zone(UUID id) {
        return zones.findById(id).filter(LocationZone::isActive)
            .orElseThrow(() -> ApiException.conflict("INVALID_LOCATION_ZONE", "Zona inválida.", Map.of("locationZoneId", id)));
    }
    private void ensureEditable(Equipment e) {
        if (e.getLocationStatus() == LocationStatus.RENTED || equipment.hasActiveRental(e.getId())) {
            throw ApiException.conflict("EQUIPMENT_RENTED", "El equipo alquilado no se puede modificar.", Map.of("equipmentCode", e.getEquipmentCode()));
        }
    }
    private String code() { return String.format("EQ-%03d", equipment.nextCodeNumber()); }
    private UUID currentActor() { return audit.currentActorId(); }
}
