package com.rentalvisualba.equipment.controller;

import com.rentalvisualba.equipment.dto.PublicEquipmentResponse;
import com.rentalvisualba.equipment.dto.CatalogEquipmentResponse;
import com.rentalvisualba.equipment.service.EquipmentService;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/public")
public class PublicEquipmentController {
    private final EquipmentService service;

    public PublicEquipmentController(EquipmentService service) {
        this.service = service;
    }

    @GetMapping("/equipment")
    public List<PublicEquipmentResponse> list() {
        return service.publicCatalog();
    }

    @GetMapping("/catalog")
    public List<CatalogEquipmentResponse> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(defaultValue = "false") boolean availableOnly
    ) {
        return service.searchPublicCatalog(
            q,
            category,
            parseDate(startDate),
            parseDate(endDate),
            availableOnly
        );
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Las fechas deben tener el formato AAAA-MM-DD."
            );
        }
    }
}
