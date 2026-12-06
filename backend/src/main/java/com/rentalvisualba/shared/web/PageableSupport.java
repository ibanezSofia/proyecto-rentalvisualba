package com.rentalvisualba.shared.web;

import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageableSupport {
    private PageableSupport() {}

    public static Pageable sanitize(
        Pageable pageable,
        Map<String, String> allowedProperties,
        String defaultSortProperty,
        int maxPageSize
    ) {
        int size = Math.min(Math.max(pageable.getPageSize(), 1), maxPageSize);
        int number = Math.max(pageable.getPageNumber(), 0);
        List<Sort.Order> orders = pageable.getSort().stream()
            .filter((order) -> allowedProperties.containsKey(order.getProperty()))
            .map((order) -> new Sort.Order(order.getDirection(), allowedProperties.get(order.getProperty())))
            .toList();
        Sort sort = orders.isEmpty()
            ? Sort.by(defaultSortProperty).ascending()
            : Sort.by(orders);
        return PageRequest.of(number, size, sort);
    }
}
