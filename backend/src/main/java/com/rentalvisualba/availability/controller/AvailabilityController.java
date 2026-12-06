package com.rentalvisualba.availability.controller;

import com.rentalvisualba.availability.dto.AvailabilityRequest;
import com.rentalvisualba.availability.dto.AvailabilityResponse;
import com.rentalvisualba.availability.service.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/availability")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class AvailabilityController {
    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    @PostMapping("/check")
    public AvailabilityResponse check(@Valid @RequestBody AvailabilityRequest request) {
        return service.check(request);
    }
}
