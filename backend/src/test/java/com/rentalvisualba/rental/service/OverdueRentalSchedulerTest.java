package com.rentalvisualba.rental.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rentalvisualba.client.entity.Client;
import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OverdueRentalSchedulerTest {
    @Mock
    private RentalRepository rentals;

    @Test
    void marksOnlyActiveRentalsWhoseReturnDateIsBeforeTodayAsOverdue() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        Rental overdue = rental(RentalStatus.ACTIVE, today.minusDays(1));
        List<Rental> overdueRentals = List.of(overdue);
        when(rentals.findByStatusAndEndDateBefore(RentalStatus.ACTIVE, today))
            .thenReturn(overdueRentals);

        new OverdueRentalScheduler(rentals).markOverdueRentals();

        assertEquals(RentalStatus.EN_MORA, overdue.getStatus());
        verify(rentals).findByStatusAndEndDateBefore(RentalStatus.ACTIVE, today);
        verify(rentals).saveAll(overdueRentals);
    }

    private Rental rental(RentalStatus status, LocalDate endDate) {
        return new Rental(
            new Client("Cliente", "cliente@example.com", "1122334455", "12345678", null),
            null,
            status,
            endDate.minusDays(1),
            endDate,
            BigDecimal.TEN
        );
    }
}
