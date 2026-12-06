package com.rentalvisualba.auth.dto;

import java.time.Instant;

public record LoginResponse(EmployeeProfile employee, Instant expiresAt) {}
