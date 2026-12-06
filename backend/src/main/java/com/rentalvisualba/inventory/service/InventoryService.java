package com.rentalvisualba.inventory.service;

import com.rentalvisualba.inventory.dto.InventoryItemResponse;
import com.rentalvisualba.inventory.dto.InventoryQuery;
import com.rentalvisualba.inventory.dto.InventoryResponse;
import com.rentalvisualba.inventory.entity.InventoryItemView;
import com.rentalvisualba.inventory.repository.InventoryItemViewRepository;
import com.rentalvisualba.shared.web.PageableSupport;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ITEM_TYPES = Set.of("EQUIPMENT", "KIT");
    private static final Set<String> COMBINED_STATES = Set.of("AVAILABLE", "RENTED", "NEEDS_ATTENTION");
    private static final Map<String, String> SORTABLE = Map.of(
        "name", "name",
        "code", "code",
        "dailyPrice", "dailyPrice"
    );

    private final InventoryItemViewRepository inventory;

    public InventoryService(InventoryItemViewRepository inventory) {
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public InventoryResponse list(InventoryQuery query, Pageable pageable) {
        String itemType = normalized(query.itemType());
        String combinedState = normalized(query.combinedState());
        if (itemType != null && !ITEM_TYPES.contains(itemType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de ítem inválido.");
        }
        if (combinedState != null && !COMBINED_STATES.contains(combinedState)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado combinado inválido.");
        }

        Specification<InventoryItemView> spec = (root, criteriaQuery, cb) -> cb.conjunction();
        if (query.q() != null && !query.q().isBlank()) {
            String term = "%" + query.q().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteriaQuery, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), term),
                cb.like(cb.lower(root.get("code")), term)
            ));
        }
        if (itemType != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("itemType"), itemType));
        }
        if (query.category() != null && !query.category().isBlank()) {
            String category = query.category().trim();
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("category"), category));
        }
        if (query.locationZoneId() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("locationZoneId"), query.locationZoneId()));
        }
        if (query.locationStatus() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("locationStatus"), query.locationStatus()));
        }
        if (query.technicalStatus() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("technicalStatus"), query.technicalStatus()));
        }
        if (query.available() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("available"), query.available()));
        }
        if (combinedState != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.equal(root.get("combinedState"), combinedState));
        }
        if (query.minPrice() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.greaterThanOrEqualTo(root.get("dailyPrice"), query.minPrice()));
        }
        if (query.maxPrice() != null) {
            spec = spec.and((root, criteriaQuery, cb) -> cb.lessThanOrEqualTo(root.get("dailyPrice"), query.maxPrice()));
        }

        Pageable sanitized = PageableSupport.sanitize(pageable, SORTABLE, "name", MAX_PAGE_SIZE);
        return InventoryResponse.from(inventory.findAll(spec, sanitized).map(InventoryItemResponse::from));
    }

    private String normalized(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
