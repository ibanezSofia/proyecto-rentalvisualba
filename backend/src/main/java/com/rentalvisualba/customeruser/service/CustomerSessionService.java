package com.rentalvisualba.customeruser.service;

import com.rentalvisualba.customeruser.entity.CustomerSession;
import com.rentalvisualba.customeruser.entity.CustomerUser;
import com.rentalvisualba.customeruser.repository.CustomerSessionRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerSessionService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final CustomerSessionRepository sessions;
    private final Duration lifetime;

    public CustomerSessionService(
        CustomerSessionRepository sessions,
        @Value("${app.customer-auth.session-lifetime:PT720H}") Duration lifetime
    ) {
        if (lifetime.isZero() || lifetime.isNegative()) {
            throw new IllegalArgumentException("La duración de sesión del cliente debe ser positiva.");
        }
        this.sessions = sessions;
        this.lifetime = lifetime;
    }

    @Transactional
    public IssuedSession create(CustomerUser customerUser) {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        Instant expiresAt = Instant.now().plus(lifetime);
        sessions.save(new CustomerSession(customerUser, hashToken(token), expiresAt));
        return new IssuedSession(token, expiresAt);
    }

    @Transactional(readOnly = true)
    public Optional<CustomerSession> authenticate(String token) {
        if (!isValidToken(token)) {
            return Optional.empty();
        }
        return sessions.findActiveByTokenHash(hashToken(token), Instant.now());
    }

    @Transactional
    public void revoke(String token) {
        if (!isValidToken(token)) {
            return;
        }
        sessions.findByTokenHashAndRevokedAtIsNull(hashToken(token))
            .ifPresent(session -> session.revoke(Instant.now()));
    }

    private boolean isValidToken(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible.", exception);
        }
    }

    public record IssuedSession(String token, Instant expiresAt) {}
}
