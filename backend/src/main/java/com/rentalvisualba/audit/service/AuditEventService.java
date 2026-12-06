package com.rentalvisualba.audit.service;

import com.rentalvisualba.audit.entity.AuditEvent;
import com.rentalvisualba.audit.repository.AuditEventRepository;
import java.util.UUID;
import com.rentalvisualba.employee.entity.Employee;
import com.rentalvisualba.employee.repository.EmployeeRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditEventService {
    private final AuditEventRepository auditEvents;
    private final EmployeeRepository employees;

    public AuditEventService(AuditEventRepository auditEvents, EmployeeRepository employees) {
        this.auditEvents = auditEvents;
        this.employees = employees;
    }

    public void record(UUID actorId, String action, String resourceType, UUID resourceId) {
        auditEvents.save(new AuditEvent(actorId, action, resourceType, resourceId));
    }

    public void recordPublic(String action, String resourceType, UUID resourceId) {
        auditEvents.save(new AuditEvent(null, action, resourceType, resourceId));
    }

    public UUID currentActorId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return employees.findByEmailIgnoreCase(email).map(Employee::getId)
            .orElseThrow(() -> new IllegalStateException("No se pudo identificar al usuario actuante."));
    }
}
