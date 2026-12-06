package com.rentalvisualba.inventory.controller;

import com.rentalvisualba.inventory.dto.InventoryQuery;
import com.rentalvisualba.inventory.dto.InventoryResponse;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.inventory.entity.TechnicalStatus;
import com.rentalvisualba.inventory.service.InventoryService;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public InventoryResponse list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemType,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) UUID locationZoneId,
        @RequestParam(required = false) LocationStatus locationStatus,
        @RequestParam(required = false) TechnicalStatus technicalStatus,
        @RequestParam(required = false) Boolean available,
        @RequestParam(required = false) String combinedState,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @PageableDefault(size = 10, sort = "name") Pageable pageable
    ) {
        return service.list(new InventoryQuery(
            q, itemType, category, locationZoneId, locationStatus, technicalStatus,
            available, combinedState, minPrice, maxPrice
        ), pageable);
    }
}
