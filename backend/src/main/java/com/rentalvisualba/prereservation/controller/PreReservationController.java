package com.rentalvisualba.prereservation.controller;

import com.rentalvisualba.prereservation.dto.PreReservationRequests;
import com.rentalvisualba.prereservation.dto.PreReservationResponse;
import com.rentalvisualba.prereservation.service.PreReservationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pre-reservations")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class PreReservationController {
    private final PreReservationService service;

    public PreReservationController(PreReservationService service) {
        this.service = service;
    }

    @GetMapping
    public List<PreReservationResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PreReservationResponse create(@Valid @RequestBody PreReservationRequests.Create request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public PreReservationResponse update(
        @PathVariable UUID id,
        @Valid @RequestBody PreReservationRequests.Update request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/decision")
    public PreReservationResponse decide(
        @PathVariable UUID id,
        @Valid @RequestBody PreReservationRequests.Decision request
    ) {
        return service.decide(id, request);
    }

    @PostMapping("/{id}/check-out")
    public PreReservationResponse checkOut(@PathVariable UUID id) {
        return service.checkOut(id);
    }
}
