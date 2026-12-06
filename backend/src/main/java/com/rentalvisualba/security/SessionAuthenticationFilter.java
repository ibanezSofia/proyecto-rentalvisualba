package com.rentalvisualba.security;

import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private static final String EMPLOYEE_SESSION_KEY = "authenticatedEmployee";
    private final EmployeeRepository employees;

    public SessionAuthenticationFilter(EmployeeRepository employees) {
        this.employees = employees;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/api/v1/customer/");
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute(EMPLOYEE_SESSION_KEY);
        if (value instanceof UUID id) {
            employees.findById(id).filter(Employee::isActive).ifPresent(employee -> {
                var authority = new SimpleGrantedAuthority("ROLE_" + employee.getRole().name());
                var authentication = new UsernamePasswordAuthenticationToken(
                    employee.getEmail(),
                    null,
                    java.util.List.of(authority)
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }
        filterChain.doFilter(request, response);
    }
}
