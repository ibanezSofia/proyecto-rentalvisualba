package com.rentalvisualba.equipment.repository;
import com.rentalvisualba.equipment.entity.Equipment;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID>, JpaSpecificationExecutor<Equipment> {
    Optional<Equipment> findByEquipmentCode(String code);
    boolean existsByLocationZoneId(UUID zoneId);
    List<Equipment> findByNameContainingIgnoreCaseOrEquipmentCodeContainingIgnoreCase(String name, String code);

    @Query("SELECT e.equipmentCode FROM Equipment e WHERE e.locationZone.id = :zoneId ORDER BY e.equipmentCode")
    List<String> findCodesByLocationZoneId(UUID zoneId);

    @Query(value = """
        SELECT EXISTS (
            SELECT 1
            FROM rental_items ri
            JOIN rentals r ON r.id = ri.rental_id
            WHERE ri.equipment_id = :equipmentId
              AND r.status IN ('ACTIVE', 'EN_MORA')
              AND NOT EXISTS (SELECT 1 FROM return_operations ro WHERE ro.rental_item_id = ri.id)
        )
        """, nativeQuery = true)
    boolean hasActiveRental(UUID equipmentId);

    @Query(value = """
        SELECT COUNT(*)
        FROM equipment e
        WHERE e.location_status = 'IN_DEPOT'
          AND e.technical_status = 'OPTIMAL'
          AND NOT EXISTS (
              SELECT 1
              FROM rental_items ri
              JOIN rentals r ON r.id = ri.rental_id
              WHERE ri.equipment_id = e.id
                AND r.status IN ('ACTIVE', 'EN_MORA')
              AND NOT EXISTS (SELECT 1 FROM return_operations ro WHERE ro.rental_item_id = ri.id)
          )
        """, nativeQuery = true)
    long countAvailableForRental();

    @Query(value = "SELECT nextval('equipment_code_seq')", nativeQuery = true)
    long nextCodeNumber();
}
