package com.rentalvisualba.customeruser.controller;

import com.rentalvisualba.customeruser.dto.CustomerLoginRequest;
import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.customeruser.dto.CustomerRegistrationRequest;
import com.rentalvisualba.customeruser.service.CustomerAuthService;
import com.rentalvisualba.customeruser.service.CustomerAuthService.AuthenticatedCustomer;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/auth")
public class CustomerAuthController {
    public static final String SESSION_COOKIE_NAME = "CUSTOMER_SESSION";
    private static final String SESSION_COOKIE_PATH = "/api/v1/customer";

    private final CustomerAuthService authService;
    private final CustomerSessionService sessions;
    private final boolean secureCookie;

    public CustomerAuthController(
        CustomerAuthService authService,
        CustomerSessionService sessions,
        @Value("${app.customer-auth.cookie-secure:false}") boolean secureCookie
    ) {
        this.authService = authService;
        this.sessions = sessions;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<CustomerProfile> register(
        @Valid @RequestBody CustomerRegistrationRequest request
    ) {
        return authenticatedResponse(authService.register(request), HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<CustomerProfile> login(@Valid @RequestBody CustomerLoginRequest request) {
        return authenticatedResponse(authService.login(request), HttpStatus.OK);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        sessions.revoke(readCookie(request));
        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, clearedSessionCookie().toString())
            .build();
    }

    @GetMapping("/me")
    public CustomerProfile me(Authentication authentication) {
        return (CustomerProfile) authentication.getPrincipal();
    }

    private ResponseEntity<CustomerProfile> authenticatedResponse(
        AuthenticatedCustomer customer,
        HttpStatus status
    ) {
        Duration maxAge = Duration.between(Instant.now(), customer.profile().expiresAt());
        return ResponseEntity.status(status)
            .header(HttpHeaders.SET_COOKIE, sessionCookie(customer.token(), maxAge).toString())
            .body(customer.profile());
    }

    private ResponseCookie sessionCookie(String token, Duration maxAge) {
        return ResponseCookie.from(SESSION_COOKIE_NAME, token)
            .httpOnly(true)
            .secure(secureCookie)
            .path(SESSION_COOKIE_PATH)
            .sameSite("Lax")
            .maxAge(maxAge)
            .build();
    }

    private ResponseCookie clearedSessionCookie() {
        return ResponseCookie.from(SESSION_COOKIE_NAME, "")
            .httpOnly(true)
            .secure(secureCookie)
            .path(SESSION_COOKIE_PATH)
            .sameSite("Lax")
            .maxAge(Duration.ZERO)
            .build();
    }

    private String readCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (var cookie : request.getCookies()) {
            if (SESSION_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
