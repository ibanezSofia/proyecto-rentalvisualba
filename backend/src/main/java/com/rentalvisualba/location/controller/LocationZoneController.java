package com.rentalvisualba.location.controller;

import com.rentalvisualba.location.dto.*;
import com.rentalvisualba.location.service.LocationZoneService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/locations")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA', 'TECNICO')")
public class LocationZoneController {
    private final LocationZoneService service;

    public LocationZoneController(LocationZoneService service) {
        this.service = service;
    }

    @GetMapping
    public List<LocationZoneDto> list() {
        return service.list();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public LocationZoneDto create(@Valid @RequestBody CreateLocationZoneRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
