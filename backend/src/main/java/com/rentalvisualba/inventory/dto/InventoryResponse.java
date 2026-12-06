package com.rentalvisualba.inventory.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record InventoryResponse(List<InventoryItemResponse> items, PageMetadata page) {
    public record PageMetadata(int number, int size, long totalElements, int totalPages) {
        public static PageMetadata from(Page<?> page) {
            return new PageMetadata(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public static InventoryResponse from(Page<InventoryItemResponse> page) {
        return new InventoryResponse(page.getContent(), PageMetadata.from(page));
    }
}
