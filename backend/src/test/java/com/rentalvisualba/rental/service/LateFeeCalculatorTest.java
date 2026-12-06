package com.rentalvisualba.rental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.rental.entity.RentalStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LateFeeCalculatorTest {
    private final LateFeeCalculator calculator = new LateFeeCalculator();

    @Test
    void noFeeWhenReturnedOnOrBeforeDueDate() {
        Rental rental = rental("2026-01-01", "2026-01-03", "100.00");

        assertEquals(new BigDecimal("0.00"), calculator.calculate(rental, LocalDate.parse("2026-01-03")));
        assertEquals(new BigDecimal("0.00"), calculator.calculate(rental, LocalDate.parse("2026-01-02")));
    }

    @Test
    void chargesTwentyPercentOfEachItemDailyPriceForEveryLateDay() {
        Rental rental = rental("2026-01-01", "2026-01-03", "100.00");
        rental.addItem(new RentalItem(rental, null, new BigDecimal("50.00")));

        assertEquals(new BigDecimal("90.00"), calculator.calculate(rental, LocalDate.parse("2026-01-06")));
    }

    @Test
    void roundsTheCalculatedAmountToCents() {
        Rental rental = rental("2026-01-01", "2026-01-01", "12.34");

        assertEquals(new BigDecimal("2.47"), calculator.calculate(rental, LocalDate.parse("2026-01-02")));
    }

    @Test
    void capsEachItemFeeAtItsOriginalRentalSubtotal() {
        Rental rental = rental("2026-01-01", "2026-01-02", "100.00");
        rental.addItem(new RentalItem(rental, null, new BigDecimal("50.00")));

        assertEquals(new BigDecimal("300.00"), calculator.calculate(rental, LocalDate.parse("2026-02-01")));
    }

    private Rental rental(String startDate, String endDate, String dailyPrice) {
        Rental rental = new Rental(
            null,
            null,
            RentalStatus.EN_MORA,
            LocalDate.parse(startDate),
            LocalDate.parse(endDate),
            BigDecimal.ZERO
        );
        rental.addItem(new RentalItem(rental, null, new BigDecimal(dailyPrice)));
        return rental;
    }
}
