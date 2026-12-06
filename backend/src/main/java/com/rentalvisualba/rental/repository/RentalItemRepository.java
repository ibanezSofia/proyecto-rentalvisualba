package com.rentalvisualba.rental.repository;

import com.rentalvisualba.rental.entity.RentalItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RentalItemRepository extends JpaRepository<RentalItem, UUID> {
    @Query(value = """
        SELECT DISTINCT ri.equipment_id
        FROM rental_items ri
        JOIN rentals r ON r.id = ri.rental_id
        WHERE r.status IN ('ACTIVE', 'EN_MORA')
        """, nativeQuery = true)
    List<UUID> findActiveRentedEquipmentIds();

    @Query(value = """
        SELECT e.id AS "equipmentId", e.name AS "name", COUNT(*) AS "operationCount"
        FROM rental_items ri
        JOIN rentals r ON r.id = ri.rental_id
        JOIN equipment e ON e.id = ri.equipment_id
        WHERE r.status <> 'CANCELLED'
        GROUP BY e.id, e.name
        ORDER BY COUNT(*) DESC, e.name ASC
        LIMIT 5
        """, nativeQuery = true)
    List<EquipmentActivityProjection> findTopEquipmentActivity();

    @Query(value = """
        SELECT COUNT(DISTINCT ri.equipment_id)
        FROM rental_items ri
        JOIN rentals r ON r.id = ri.rental_id
        WHERE r.status IN ('ACTIVE', 'EN_MORA')
        """, nativeQuery = true)
    long countEquipmentInOngoingRentals();
}
