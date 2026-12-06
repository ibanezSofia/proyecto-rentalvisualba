package com.rentalvisualba.client;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.client.dto.ClientStatus;
import com.rentalvisualba.client.dto.CreateClientRequest;
import com.rentalvisualba.client.dto.UpdateClientRequest;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.client.service.ClientService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {
    @Mock private ClientRepository clients;
    @Mock private AuditEventService audit;
    @InjectMocks private ClientService service;

    @Test
    void normalizesClientDataAndRecordsAudit() {
        UUID actorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        Client saved = org.mockito.Mockito.mock(Client.class);
        when(saved.getId()).thenReturn(clientId);
        when(clients.saveAndFlush(any(Client.class))).thenReturn(saved);
        when(audit.currentActorId()).thenReturn(actorId);

        service.create(new CreateClientRequest(
            "  Cliente Demo  ", "  CLIENTE@EXAMPLE.COM ", " 1155550000 ", " 30111222 ", "Notas"
        ));

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clients).saveAndFlush(captor.capture());
        Client created = captor.getValue();
        assertThat(created.getDisplayName()).isEqualTo("Cliente Demo");
        assertThat(created.getEmail()).isEqualTo("cliente@example.com");
        assertThat(created.getPhone()).isEqualTo("1155550000");
        assertThat(created.getDocumentNumber()).isEqualTo("30111222");
        assertThat(created.isActive()).isTrue();
        verify(audit).record(actorId, "CLIENT_CREATED", "Client", clientId);
    }

    @Test
    void allowsDuplicateDisplayNamesWhenUniqueIdentifiersDiffer() {
        UUID actorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        Client saved = org.mockito.Mockito.mock(Client.class);
        when(saved.getId()).thenReturn(clientId);
        when(clients.saveAndFlush(any(Client.class))).thenReturn(saved);
        when(audit.currentActorId()).thenReturn(actorId);

        service.create(new CreateClientRequest(
            "Maria Sol", "maria.sol.2@example.com", "1155550002", "30111224", null
        ));

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(clients).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getDisplayName()).isEqualTo("Maria Sol");
        verify(audit).record(actorId, "CLIENT_CREATED", "Client", clientId);
    }

    @Test
    void rejectsDuplicateEmailWithoutSaving() {
        when(clients.existsByNormalizedEmail("cliente@example.com", null)).thenReturn(true);

        assertConflict(() -> service.create(new CreateClientRequest(
            "Cliente", "CLIENTE@example.com", "1155550000", "30111222", null
        )), "Correo electrónico");

        verify(clients, never()).saveAndFlush(any());
        verify(audit, never()).record(any(), any(), any(), any());
    }

    @Test
    void rejectsDuplicatePhoneWithoutSaving() {
        when(clients.existsByNormalizedPhone("1155550000", null)).thenReturn(true);

        assertConflict(() -> service.create(new CreateClientRequest(
            "Cliente", "cliente@example.com", " 1155550000 ", "30111222", null
        )), "Teléfono");

        verify(clients, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDuplicateDocumentWithoutSaving() {
        when(clients.existsByNormalizedDocumentNumber("30111222", null)).thenReturn(true);

        assertConflict(() -> service.create(new CreateClientRequest(
            "Cliente", "cliente@example.com", "1155550000", " 30111222 ", null
        )), "Número de documento");

        verify(clients, never()).saveAndFlush(any());
    }

    @Test
    void mapsDatabaseUniquenessRaceToFieldConflict() {
        when(clients.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException(
            "duplicate key value violates unique constraint \"clients_email_key\""
        ));

        assertConflict(() -> service.create(new CreateClientRequest(
            "Cliente", "cliente@example.com", "1155550000", "30111222", null
        )), "Correo electrónico");

        verify(audit, never()).record(any(), any(), any(), any());
    }

    @Test
    void doesNotReportUnrelatedDatabaseFailuresAsDuplicateFields() {
        DataIntegrityViolationException databaseFailure = new DataIntegrityViolationException(
            "A different database constraint was violated."
        );
        when(clients.saveAndFlush(any())).thenThrow(databaseFailure);

        assertThatThrownBy(() -> service.create(new CreateClientRequest(
            "Cliente", "cliente@example.com", "1155550000", "30111222", null
        ))).isSameAs(databaseFailure);

        verify(audit, never()).record(any(), any(), any(), any());
    }

    @Test
    void updatesCustomerFieldsAndRecordsAudit() {
        UUID actorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        Client client = org.mockito.Mockito.mock(Client.class);
        Client saved = org.mockito.Mockito.mock(Client.class);
        when(clients.findById(clientId)).thenReturn(Optional.of(client));
        when(client.isActive()).thenReturn(true);
        when(saved.getId()).thenReturn(clientId);
        when(saved.isActive()).thenReturn(true);
        when(saved.getDisplayName()).thenReturn("Actualizado");
        when(clients.saveAndFlush(client)).thenReturn(saved);
        when(audit.currentActorId()).thenReturn(actorId);

        service.update(clientId, new UpdateClientRequest(
            " Actualizado ", " CLIENTE@example.com ", " 1155550001 ", " 30111223 "
        ), false);

        verify(client).updateDetails("Actualizado", "cliente@example.com", "1155550001", "30111223");
        verify(audit).record(actorId, "CLIENT_UPDATED", "Client", clientId);
    }

    @Test
    void allowsUpdatingToAnotherClientsDisplayName() {
        UUID actorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        Client client = org.mockito.Mockito.mock(Client.class);
        Client saved = org.mockito.Mockito.mock(Client.class);
        when(clients.findById(clientId)).thenReturn(Optional.of(client));
        when(client.isActive()).thenReturn(true);
        when(saved.getId()).thenReturn(clientId);
        when(saved.isActive()).thenReturn(true);
        when(saved.getDisplayName()).thenReturn("Maria Sol");
        when(clients.saveAndFlush(client)).thenReturn(saved);
        when(audit.currentActorId()).thenReturn(actorId);

        service.update(clientId, new UpdateClientRequest(
            "Maria Sol", "maria.sol.2@example.com", "1155550002", "30111224"
        ), false);

        verify(client).updateDetails("Maria Sol", "maria.sol.2@example.com", "1155550002", "30111224");
        verify(audit).record(actorId, "CLIENT_UPDATED", "Client", clientId);
    }

    @Test
    void receptionistCannotUpdateInactiveCustomer() {
        UUID clientId = UUID.randomUUID();
        Client client = org.mockito.Mockito.mock(Client.class);
        when(clients.findById(clientId)).thenReturn(Optional.of(client));
        when(client.isActive()).thenReturn(false);

        assertThatThrownBy(() -> service.update(clientId, new UpdateClientRequest(
            "Cliente", "cliente@example.com", "1155550000", "30111222"
        ), false))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(error -> ((ResponseStatusException) error).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);

        verify(clients, never()).saveAndFlush(any());
    }

    @Test
    void inactivatesCustomerWithoutDeletingHistoryAndRecordsAudit() {
        UUID actorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        Client client = org.mockito.Mockito.mock(Client.class);
        Client saved = org.mockito.Mockito.mock(Client.class);
        when(clients.findById(clientId)).thenReturn(Optional.of(client));
        when(client.isActive()).thenReturn(true);
        when(saved.getId()).thenReturn(clientId);
        when(saved.isActive()).thenReturn(false);
        when(clients.saveAndFlush(client)).thenReturn(saved);
        when(audit.currentActorId()).thenReturn(actorId);

        service.updateStatus(clientId, false);

        verify(client).setActive(false);
        verify(audit).record(actorId, "CLIENT_INACTIVATED", "Client", clientId);
    }

    @Test
    void searchesWithinStatusAndMapsPageMetadata() {
        Page<Client> results = new PageImpl<>(java.util.List.of(), org.springframework.data.domain.PageRequest.of(0, 20), 0);
        when(clients.searchByActiveAndFields(
            true, "cliente", org.springframework.data.domain.PageRequest.of(
                0, 20, org.springframework.data.domain.Sort.by("displayName").ascending()
            )
        )).thenReturn(results);

        var response = service.search(0, 20, " cliente ", ClientStatus.ACTIVE);

        assertThat(response.items()).isEmpty();
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isZero();
        assertThat(response.totalPages()).isZero();
    }

    private void assertConflict(Runnable operation, String field) {
        assertThatThrownBy(operation::run)
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> {
                ResponseStatusException responseError = (ResponseStatusException) error;
                assertThat(responseError.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(responseError.getReason()).contains(field);
            });
    }
}
