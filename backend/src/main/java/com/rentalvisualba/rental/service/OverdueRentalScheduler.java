package com.rentalvisualba.rental.service;

import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OverdueRentalScheduler {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final RentalRepository rentals;

    public OverdueRentalScheduler(RentalRepository rentals) {
        this.rentals = rentals;
    }

    @Scheduled(cron = "0 0 0 * * *", zone = "America/Argentina/Buenos_Aires")
    @Transactional
    public void markOverdueRentals() {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        List<Rental> overdueRentals = rentals.findByStatusAndEndDateBefore(
            RentalStatus.ACTIVE,
            today
        );
        if (overdueRentals.isEmpty()) {
            return;
        }

        overdueRentals.forEach(Rental::markOverdue);
        rentals.saveAll(overdueRentals);
    }
}
