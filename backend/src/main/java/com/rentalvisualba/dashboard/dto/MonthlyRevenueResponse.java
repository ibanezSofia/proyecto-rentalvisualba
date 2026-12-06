package com.rentalvisualba.dashboard.dto;

import java.math.BigDecimal;

public record MonthlyRevenueResponse(String month, String label, BigDecimal amount) {}
