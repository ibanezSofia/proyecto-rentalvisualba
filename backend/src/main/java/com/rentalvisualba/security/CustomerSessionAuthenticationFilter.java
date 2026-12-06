package com.rentalvisualba.security;

import com.rentalvisualba.customeruser.controller.CustomerAuthController;
import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.customeruser.service.CustomerSessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CustomerSessionAuthenticationFilter extends OncePerRequestFilter {
    private static final String CUSTOMER_API_PREFIX = "/api/v1/customer/";
    private final CustomerSessionService sessions;

    public CustomerSessionAuthenticationFilter(CustomerSessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(CUSTOMER_API_PREFIX);
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String token = findSessionToken(request);
        sessions.authenticate(token).ifPresent(session -> {
            var user = session.getCustomerUser();
            CustomerProfile profile = CustomerProfile.from(user, session.getExpiresAt());
            var authentication = new UsernamePasswordAuthenticationToken(
                profile,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
        });
        filterChain.doFilter(request, response);
    }

    private String findSessionToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
            .filter(cookie -> CustomerAuthController.SESSION_COOKIE_NAME.equals(cookie.getName()))
            .map(Cookie::getValue)
            .findFirst()
            .orElse(null);
    }
}
