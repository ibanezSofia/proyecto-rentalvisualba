package com.rentalvisualba.client.controller;

import com.rentalvisualba.client.dto.ClientResponse;
import com.rentalvisualba.client.dto.ClientManagementPageResponse;
import com.rentalvisualba.client.dto.ClientManagementResponse;
import com.rentalvisualba.client.dto.ClientStatus;
import com.rentalvisualba.client.dto.CreateClientRequest;
import com.rentalvisualba.client.dto.UpdateClientRequest;
import com.rentalvisualba.client.dto.UpdateClientStatusRequest;
import com.rentalvisualba.client.service.ClientService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/clients")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class ClientController {
    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public List<ClientResponse> list() {
        return clientService.list();
    }

    @GetMapping("/management")
    public ClientManagementPageResponse search(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "") String search,
        @RequestParam(defaultValue = "ACTIVE") ClientStatus status,
        Authentication authentication
    ) {
        if (status == ClientStatus.INACTIVE && !isAdministrator(authentication)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Solo un administrador puede consultar clientes inactivos."
            );
        }
        return clientService.search(page, size, search, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse create(@Valid @RequestBody CreateClientRequest request) {
        return clientService.create(request);
    }

    @PatchMapping("/{id}")
    public ClientManagementResponse update(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateClientRequest request,
        Authentication authentication
    ) {
        return clientService.update(id, request, isAdministrator(authentication));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ClientManagementResponse updateStatus(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateClientStatusRequest request
    ) {
        return clientService.updateStatus(id, request.active());
    }

    private boolean isAdministrator(Authentication authentication) {
        return authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }
}
