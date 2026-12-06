package com.rentalvisualba.dashboard.dto;

import java.math.BigDecimal;

public record DashboardKpisResponse(
    BigDecimal monthlyRevenue,
    BigDecimal monthlyRevenueChangePercent,
    long activeRentals,
    long availableEquipment,
    long totalEquipment,
    BigDecimal occupancyPercent
) {}
