package com.rentalvisualba.rental.repository;

import java.math.BigDecimal;

public interface MonthlyRevenueProjection {
    String getMonth();
    BigDecimal getAmount();
}
