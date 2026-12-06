package com.rentalvisualba.equipment.controller;
import com.rentalvisualba.equipment.dto.*;
import com.rentalvisualba.equipment.service.EquipmentService;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/equipment")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class EquipmentController {
    private final EquipmentService service;
    public EquipmentController(EquipmentService service) { this.service = service; }
    @GetMapping public Page<EquipmentResponse> list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) UUID locationZoneId,
        @RequestParam(required = false) LocationStatus locationStatus,
        @RequestParam(required = false) TechnicalStatus technicalStatus,
        @RequestParam(required = false) Boolean available,
        @PageableDefault(size = 10, sort = "name") Pageable pageable
    ) {
        return service.list(new EquipmentQuery(q, category, locationZoneId, locationStatus, technicalStatus, available), pageable);
    }
    @GetMapping("/{id}") public EquipmentResponse get(@PathVariable UUID id) { return service.get(id); }
    @PostMapping @PreAuthorize("hasRole('ADMINISTRADOR')") @ResponseStatus(HttpStatus.CREATED) public EquipmentResponse create(@Valid @RequestBody EquipmentRequests.Create request) { return service.create(request); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") public EquipmentResponse update(@PathVariable UUID id, @Valid @RequestBody EquipmentRequests.Update request) { return service.update(id, request); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id) { service.delete(id); }
}
