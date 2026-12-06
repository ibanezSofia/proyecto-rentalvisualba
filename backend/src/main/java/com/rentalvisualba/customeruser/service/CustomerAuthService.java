package com.rentalvisualba.customeruser.service;

import com.rentalvisualba.audit.service.AuditEventService;
import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.client.repository.ClientRepository;
import com.rentalvisualba.customeruser.dto.CustomerLoginRequest;
import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.customeruser.dto.CustomerRegistrationRequest;
import com.rentalvisualba.customeruser.entity.CustomerUser;
import com.rentalvisualba.customeruser.repository.CustomerUserRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerAuthService {
    private final ClientRepository clients;
    private final CustomerUserRepository customerUsers;
    private final CustomerSessionService sessions;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService audit;

    public CustomerAuthService(
        ClientRepository clients,
        CustomerUserRepository customerUsers,
        CustomerSessionService sessions,
        PasswordEncoder passwordEncoder,
        AuditEventService audit
    ) {
        this.clients = clients;
        this.customerUsers = customerUsers;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional
    public AuthenticatedCustomer register(CustomerRegistrationRequest request) {
        String email = normalizeEmail(request.email());
        String documentNumber = request.documentNumber().trim();
        if (clients.findByEmailIgnoreCase(email).isPresent()
            || clients.existsByDocumentNumber(documentNumber)
            || customerUsers.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No se pudo crear la cuenta con los datos ingresados. Verificá el correo y documento."
            );
        }

        Client client = clients.save(new Client(
            request.displayName().trim(),
            email,
            request.phone().trim(),
            documentNumber,
            null
        ));
        CustomerUser customerUser = customerUsers.save(new CustomerUser(
            client,
            email,
            passwordEncoder.encode(request.password())
        ));
        CustomerSessionService.IssuedSession issuedSession = sessions.create(customerUser);
        audit.recordPublic("CUSTOMER_REGISTERED", "CustomerUser", customerUser.getId());
        return new AuthenticatedCustomer(
            CustomerProfile.from(customerUser, issuedSession.expiresAt()),
            issuedSession.token()
        );
    }

    @Transactional
    public AuthenticatedCustomer login(CustomerLoginRequest request) {
        CustomerUser customerUser = customerUsers.findByEmailIgnoreCase(normalizeEmail(request.email()))
            .filter(CustomerUser::isEnabled)
            .filter(user -> passwordEncoder.matches(request.password(), user.getPasswordHash()))
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        CustomerSessionService.IssuedSession issuedSession = sessions.create(customerUser);
        return new AuthenticatedCustomer(
            CustomerProfile.from(customerUser, issuedSession.expiresAt()),
            issuedSession.token()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record AuthenticatedCustomer(CustomerProfile profile, String token) {}
}
