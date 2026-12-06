package com.rentalvisualba.returnoperation.controller;

import com.rentalvisualba.returnoperation.dto.ReturnRequests;
import com.rentalvisualba.returnoperation.dto.ReturnResponses;
import com.rentalvisualba.returnoperation.service.ReturnService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/returns")
@PreAuthorize("hasRole('TECNICO')")
public class ReturnController {
    private final ReturnService service;

    public ReturnController(ReturnService service) {
        this.service = service;
    }

    @GetMapping("/assigned")
    public List<ReturnResponses.Assigned> assigned() {
        return service.assigned();
    }

    @GetMapping("/equipment/{equipmentId}/calendar")
    public List<ReturnResponses.CalendarEvent> calendar(@PathVariable UUID equipmentId) {
        return service.calendar(equipmentId);
    }

    @PostMapping("/{returnId}/check-in")
    public ReturnResponses.CheckInResult checkIn(
            @PathVariable UUID returnId,
            @Valid @RequestBody ReturnRequests.CheckIn request) {
        return service.checkIn(returnId, request);
    }
}
