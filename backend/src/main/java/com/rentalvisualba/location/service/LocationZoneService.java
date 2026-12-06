package com.rentalvisualba.location.service;
import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.location.dto.*;
import com.rentalvisualba.location.entity.LocationZone;
import com.rentalvisualba.location.repository.LocationZoneRepository;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.shared.error.ApiException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LocationZoneService {
    private final LocationZoneRepository zones; private final EquipmentRepository equipment; private final AuditEventService audit;
    public LocationZoneService(LocationZoneRepository zones, EquipmentRepository equipment, AuditEventService audit) { this.zones = zones; this.equipment = equipment; this.audit = audit; }
    public List<LocationZoneDto> list() { return zones.findByActiveTrueOrderByNameAsc().stream().map(LocationZoneDto::from).toList(); }
    @Transactional public LocationZoneDto create(CreateLocationZoneRequest request) {
        String name = request.name().trim();
        if (zones.findByNameIgnoreCase(name).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "La zona ya existe.");
        LocationZone saved = zones.save(new LocationZone(name)); audit.record(currentActor(), "LOCATION_CREATED", "LocationZone", saved.getId()); return LocationZoneDto.from(saved);
    }
    @Transactional public void delete(UUID id) {
        LocationZone zone = zones.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Zona no encontrada."));
        List<String> affectedCodes = equipment.findCodesByLocationZoneId(id);
        if (!affectedCodes.isEmpty()) throw ApiException.conflict("LOCATION_ZONE_IN_USE", "La zona está asignada a equipos.", Map.of("equipmentCodes", affectedCodes));
        zone.setActive(false); zones.save(zone); audit.record(currentActor(), "LOCATION_DELETED", "LocationZone", id);
    }
    private UUID currentActor() { return audit.currentActorId(); }
}
