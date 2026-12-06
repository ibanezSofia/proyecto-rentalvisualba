package com.rentalvisualba.rental.repository;

import com.rentalvisualba.rental.entity.Rental;
import com.rentalvisualba.rental.entity.RentalStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RentalRepository extends JpaRepository<Rental, UUID> {
    @EntityGraph(attributePaths = {"client", "items", "items.equipment"})
    List<Rental> findDistinctByStatusInOrderByCreatedAtDesc(List<RentalStatus> statuses);

    List<Rental> findByStatusAndEndDateBefore(RentalStatus status, LocalDate endDate);

    long countByStatusIn(List<RentalStatus> statuses);

    Optional<Rental> findByPreReservationId(UUID preReservationId);

    @Query(value = """
        SELECT to_char(start_date, 'YYYY-MM') AS month, SUM(total_amount) AS amount
        FROM rentals
        WHERE status <> 'CANCELLED'
          AND start_date >= :fromDate
          AND start_date < :untilDate
        GROUP BY to_char(start_date, 'YYYY-MM')
        """, nativeQuery = true)
    List<MonthlyRevenueProjection> findMonthlyRevenue(
        @Param("fromDate") LocalDate fromDate,
        @Param("untilDate") LocalDate untilDate
    );
}
