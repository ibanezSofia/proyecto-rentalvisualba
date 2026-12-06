package com.rentalvisualba.client.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.client.dto.ClientManagementPageResponse;
import com.rentalvisualba.client.dto.ClientManagementResponse;
import com.rentalvisualba.client.dto.ClientStatus;
import com.rentalvisualba.client.dto.ClientResponse;
import com.rentalvisualba.client.dto.CreateClientRequest;
import com.rentalvisualba.client.dto.UpdateClientRequest;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import java.util.Locale;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClientService {
    private final ClientRepository clients;
    private final AuditEventService audit;

    public ClientService(ClientRepository clients, AuditEventService audit) {
        this.clients = clients;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> list() {
        return clients.findAllByActiveTrueOrderByDisplayNameAsc().stream()
            .map(ClientResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public ClientManagementPageResponse search(
        int page,
        int size,
        String search,
        ClientStatus status
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La página o el tamaño no son válidos.");
        }
        Page<Client> results = clients.searchByActiveAndFields(
            status == ClientStatus.ACTIVE,
            search == null ? "" : search.trim(),
            PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "displayName"))
        );
        return ClientManagementPageResponse.from(results);
    }

    @Transactional
    public ClientResponse create(CreateClientRequest request) {
        String displayName = request.displayName().trim();
        String email = normalizeEmail(request.email());
        String phone = request.phone().trim();
        String documentNumber = request.documentNumber().trim();
        validateUniqueFields(email, phone, documentNumber, null);
        Client saved = save(new Client(displayName, email, phone, documentNumber, request.notes()));
        audit.record(audit.currentActorId(), "CLIENT_CREATED", "Client", saved.getId());
        return ClientResponse.from(saved);
    }

    @Transactional
    public ClientManagementResponse update(UUID id, UpdateClientRequest request, boolean administrator) {
        Client client = clients.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el cliente."));
        if (!client.isActive() && !administrator) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tenés permisos para editar un cliente inactivo.");
        }

        String displayName = request.displayName().trim();
        String email = normalizeEmail(request.email());
        String phone = request.phone().trim();
        String documentNumber = request.documentNumber().trim();
        validateUniqueFields(email, phone, documentNumber, id);

        client.updateDetails(displayName, email, phone, documentNumber);
        Client saved = save(client);
        audit.record(audit.currentActorId(), "CLIENT_UPDATED", "Client", saved.getId());
        return ClientManagementResponse.from(saved);
    }

    @Transactional
    public ClientManagementResponse updateStatus(UUID id, boolean active) {
        Client client = clients.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el cliente."));
        if (client.isActive() == active) {
            return ClientManagementResponse.from(client);
        }

        client.setActive(active);
        Client saved = save(client);
        audit.record(
            audit.currentActorId(),
            active ? "CLIENT_REACTIVATED" : "CLIENT_INACTIVATED",
            "Client",
            saved.getId()
        );
        return ClientManagementResponse.from(saved);
    }

    private void validateUniqueFields(
        String email,
        String phone,
        String documentNumber,
        UUID excludeId
    ) {
        if (clients.existsByNormalizedEmail(email, excludeId)) {
            throw duplicateField("Correo electrónico");
        }
        if (clients.existsByNormalizedPhone(phone, excludeId)) {
            throw duplicateField("Teléfono");
        }
        if (clients.existsByNormalizedDocumentNumber(documentNumber, excludeId)) {
            throw duplicateField("Número de documento");
        }
    }

    private Client save(Client client) {
        try {
            return clients.saveAndFlush(client);
        } catch (DataIntegrityViolationException exception) {
            String field = messageField(exception);
            if (field == null) {
                throw exception;
            }
            throw duplicateField(field);
        }
    }

    private ResponseStatusException duplicateField(String field) {
        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Ya existe un cliente con ese valor para " + field + "."
        );
    }

    private String messageField(DataIntegrityViolationException exception) {
        String message = exception.getMostSpecificCause().getMessage();
        if (message != null && message.contains("uk_clients_email_normalized")) {
            return "Correo electrónico";
        }
        if (message != null && message.contains("clients_email_key")) {
            return "Correo electrónico";
        }
        if (message != null && message.contains("uk_clients_phone_normalized")) {
            return "Teléfono";
        }
        if (message != null && message.contains("uk_clients_document_number_normalized")) {
            return "Número de documento";
        }
        if (message != null && message.contains("clients_document_number_key")) {
            return "Número de documento";
        }
        return null;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
