package com.rentalvisualba.customeruser.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.customeruser.dto.CustomerLoginRequest;
import com.rentalvisualba.customeruser.dto.CustomerRegistrationRequest;
import com.rentalvisualba.customeruser.entity.CustomerUser;
import com.rentalvisualba.customeruser.repository.CustomerUserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CustomerAuthServiceTest {
    @Mock
    private ClientRepository clients;

    @Mock
    private CustomerUserRepository customerUsers;

    @Mock
    private CustomerSessionService sessions;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditEventService audit;

    @InjectMocks
    private CustomerAuthService service;

    @Test
    void registrationCreatesClientHashedPasswordAndSession() {
        UUID clientId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Instant expiresAt = Instant.now().plusSeconds(3600);
        when(clients.findByEmailIgnoreCase("client@example.com")).thenReturn(Optional.empty());
        when(clients.existsByDocumentNumber("12345678")).thenReturn(false);
        when(customerUsers.existsByEmailIgnoreCase("client@example.com")).thenReturn(false);
        when(clients.save(any(Client.class))).thenAnswer(invocation -> {
            Client client = invocation.getArgument(0);
            ReflectionTestUtils.setField(client, "id", clientId);
            return client;
        });
        when(passwordEncoder.encode("long-password-123")).thenReturn("argon-hash");
        when(customerUsers.save(any(CustomerUser.class))).thenAnswer(invocation -> {
            CustomerUser user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", userId);
            return user;
        });
        when(sessions.create(any(CustomerUser.class)))
            .thenReturn(new CustomerSessionService.IssuedSession("random-session-token", expiresAt));

        var result = service.register(new CustomerRegistrationRequest(
            " Cliente ",
            "CLIENT@example.com ",
            " 1122334455 ",
            " 12345678 ",
            "long-password-123"
        ));

        assertEquals(userId, result.profile().id());
        assertEquals(clientId, result.profile().clientId());
        assertEquals("client@example.com", result.profile().email());
        assertEquals("random-session-token", result.token());
        ArgumentCaptor<CustomerUser> userCaptor = ArgumentCaptor.forClass(CustomerUser.class);
        verify(customerUsers).save(userCaptor.capture());
        assertEquals("argon-hash", userCaptor.getValue().getPasswordHash());
        verify(audit).recordPublic("CUSTOMER_REGISTERED", "CustomerUser", userId);
    }

    @Test
    void registrationDoesNotLinkAnExistingClientWithoutVerification() {
        when(clients.findByEmailIgnoreCase("client@example.com"))
            .thenReturn(Optional.of(new Client("Existing", "client@example.com", "1122334455", "12345678", null)));

        assertThrows(ResponseStatusException.class, () -> service.register(new CustomerRegistrationRequest(
            "Existing",
            "client@example.com",
            "1122334455",
            "12345678",
            "long-password-123"
        )));

        verify(customerUsers, never()).save(any(CustomerUser.class));
        verify(sessions, never()).create(any(CustomerUser.class));
    }

    @Test
    void loginUsesSameCredentialFailureForUnknownEmailAndWrongPassword() {
        CustomerUser user = new CustomerUser(
            new Client("Cliente", "client@example.com", "1122334455", "12345678", null),
            "client@example.com",
            "argon-hash"
        );
        when(customerUsers.findByEmailIgnoreCase("client@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "argon-hash")).thenReturn(false);

        assertThrows(
            BadCredentialsException.class,
            () -> service.login(new CustomerLoginRequest(" CLIENT@example.com ", "wrong-password"))
        );

        verify(sessions, never()).create(any(CustomerUser.class));
    }

    @Test
    void loginCreatesANewCustomerSessionForValidCredentials() {
        Instant expiresAt = Instant.now().plusSeconds(3600);
        Client client = new Client("Cliente", "client@example.com", "1122334455", "12345678", null);
        ReflectionTestUtils.setField(client, "id", UUID.randomUUID());
        CustomerUser user = new CustomerUser(client, "client@example.com", "argon-hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        when(customerUsers.findByEmailIgnoreCase("client@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("long-password-123", "argon-hash")).thenReturn(true);
        when(sessions.create(user))
            .thenReturn(new CustomerSessionService.IssuedSession("random-session-token", expiresAt));

        var result = service.login(new CustomerLoginRequest(" CLIENT@example.com ", "long-password-123"));

        assertEquals(user.getId(), result.profile().id());
        assertEquals("random-session-token", result.token());
        verify(sessions).create(user);
    }
}
