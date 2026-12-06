package com.rentalvisualba.prereservation.repository;

import com.rentalvisualba.prereservation.entity.PreReservation;
import com.rentalvisualba.prereservation.entity.PreReservationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PreReservationRepository extends JpaRepository<PreReservation, UUID> {
    @EntityGraph(attributePaths = {"client", "items", "items.equipment"})
    List<PreReservation> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PreReservation p where p.id = :id")
    Optional<PreReservation> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        select distinct item.equipment.id
        from PreReservationItem item
        where item.preReservation.status <> :rejectedStatus
          and item.preReservation.startDate <= :endDate
          and item.preReservation.endDate >= :startDate
          and item.equipment.id in :equipmentIds
          and item.preReservation.id <> :excludeId
        """)
    List<UUID> findConflictingPreReservationEquipmentIds(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("equipmentIds") List<UUID> equipmentIds,
        @Param("excludeId") UUID excludeId,
        @Param("rejectedStatus") PreReservationStatus rejectedStatus
    );

    @Query(value = """
        SELECT DISTINCT ri.equipment_id
        FROM rental_items ri
        JOIN rentals r ON r.id = ri.rental_id
        WHERE r.status IN ('ACTIVE', 'EN_MORA')
          AND r.start_date <= :endDate
          AND r.end_date >= :startDate
          AND ri.equipment_id IN (:equipmentIds)
        """, nativeQuery = true)
    List<UUID> findActiveRentalEquipmentIds(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        @Param("equipmentIds") List<UUID> equipmentIds
    );
}
