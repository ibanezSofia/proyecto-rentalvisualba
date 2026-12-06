package com.rentalvisualba.rental.service;

import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

@Component
public class LateFeeCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public BigDecimal calculate(Rental rental, LocalDate returnedAt) {
        if (!returnedAt.isAfter(rental.getEndDate())) {
            return BigDecimal.ZERO.setScale(2);
        }

        long overdueDays = ChronoUnit.DAYS.between(rental.getEndDate(), returnedAt);
        long rentalDays = ChronoUnit.DAYS.between(rental.getStartDate(), rental.getEndDate()) + 1;
        return rental.getItems().stream()
            .map(item -> calculateItemFee(item, rental, overdueDays, rentalDays))
            .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private BigDecimal calculateItemFee(
        RentalItem item,
        Rental rental,
        long overdueDays,
        long rentalDays
    ) {
        BigDecimal itemRentalAmount = item.getDailyPrice()
            .multiply(BigDecimal.valueOf(rentalDays))
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal uncappedFee = item.getDailyPrice()
            .multiply(rental.getLateFeeRatePercent())
            .multiply(BigDecimal.valueOf(overdueDays))
            .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        return uncappedFee.min(itemRentalAmount);
    }
}
