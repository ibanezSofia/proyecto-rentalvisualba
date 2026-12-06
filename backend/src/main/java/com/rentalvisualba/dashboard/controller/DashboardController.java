package com.rentalvisualba.dashboard.controller;

import com.rentalvisualba.dashboard.dto.DashboardSummaryResponse;
import com.rentalvisualba.dashboard.service.DashboardSummaryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class DashboardController {
    private final DashboardSummaryService service;

    public DashboardController(DashboardSummaryService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public DashboardSummaryResponse getSummary() {
        return service.getSummary();
    }
}
