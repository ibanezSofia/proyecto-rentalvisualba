package com.rentalvisualba.client.dto;

import com.rentalvisualba.client.entity.Client;
import java.util.List;
import org.springframework.data.domain.Page;

public record ClientManagementPageResponse(
    List<ClientManagementResponse> items,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public static ClientManagementPageResponse from(Page<Client> clients) {
        return new ClientManagementPageResponse(
            clients.getContent().stream().map(ClientManagementResponse::from).toList(),
            clients.getNumber(),
            clients.getSize(),
            clients.getTotalElements(),
            clients.getTotalPages()
        );
    }
}
