package com.rentalvisualba.customeruser.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.customeruser.entity.CustomerSession;
import com.rentalvisualba.customeruser.entity.CustomerUser;
import com.rentalvisualba.customeruser.repository.CustomerSessionRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerSessionServiceTest {
    @Mock
    private CustomerSessionRepository sessions;

    private CustomerSessionService service;

    @BeforeEach
    void setUp() {
        service = new CustomerSessionService(sessions, Duration.ofHours(12));
    }

    @Test
    void generatedSessionTokenIsRandomAndPersistedOnlyAsHash() {
        CustomerUser user = new CustomerUser(
            new Client("Cliente", "client@example.com", "1122334455", "12345678", null),
            "client@example.com",
            "argon-hash"
        );

        var issued = service.create(user);

        assertEquals(43, issued.token().length());
        assertTrue(issued.expiresAt().isAfter(Instant.now()));
        ArgumentCaptor<CustomerSession> sessionCaptor = ArgumentCaptor.forClass(CustomerSession.class);
        verify(sessions).save(sessionCaptor.capture());
        assertEquals(64, sessionCaptor.getValue().getTokenHash().length());
        org.junit.jupiter.api.Assertions.assertNotEquals(
            issued.token(),
            sessionCaptor.getValue().getTokenHash()
        );
    }

    @Test
    void authenticatesOnlyTheHashedPresentedToken() {
        when(sessions.findActiveByTokenHash(any(String.class), any(Instant.class)))
            .thenReturn(Optional.empty());

        assertTrue(service.authenticate("a".repeat(43)).isEmpty());

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(sessions).findActiveByTokenHash(hashCaptor.capture(), any(Instant.class));
        assertEquals(64, hashCaptor.getValue().length());
    }
}
