package com.rentalvisualba.dashboard.dto;

import java.util.List;

public record DashboardSummaryResponse(
    DashboardKpisResponse kpis,
    List<MonthlyRevenueResponse> monthlyRevenue,
    List<EquipmentActivityResponse> equipmentActivity
) {}
