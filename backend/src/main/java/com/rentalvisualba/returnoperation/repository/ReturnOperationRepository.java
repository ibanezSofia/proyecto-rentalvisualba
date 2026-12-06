package com.rentalvisualba.returnoperation.repository;

import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.returnoperation.entity.ReturnOperation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnOperationRepository extends JpaRepository<ReturnOperation, UUID> {
    boolean existsByRentalItemIdAndReceivedTrue(UUID rentalItemId);

    @Query("""
            SELECT operation
            FROM ReturnOperation operation
            JOIN FETCH operation.equipment equipment
            JOIN FETCH operation.rentalItem item
            LEFT JOIN FETCH operation.destinationZone zone
            WHERE equipment.id = :equipmentId
            ORDER BY operation.recordedAt DESC
            """)
    List<ReturnOperation> findCalendarEventsByEquipmentId(@Param("equipmentId") UUID equipmentId);

    @Query("""
            SELECT ri
            FROM RentalItem ri
            JOIN FETCH ri.rental r
            JOIN FETCH ri.equipment e
            WHERE r.status IN :statuses
              AND NOT EXISTS (
                  SELECT 1 FROM ReturnOperation ro WHERE ro.rentalItem = ri AND ro.received = true
              )
            ORDER BY r.endDate ASC, e.name ASC
            """)
    List<RentalItem> findPendingReturns(@Param("statuses") List<RentalStatus> statuses);

    @Query("""
            SELECT ri
            FROM RentalItem ri
            JOIN FETCH ri.rental r
            JOIN FETCH ri.equipment e
            WHERE e.id = :equipmentId
              AND r.status IN :statuses
              AND NOT EXISTS (
                  SELECT 1 FROM ReturnOperation ro WHERE ro.rentalItem = ri AND ro.received = true
              )
            ORDER BY r.endDate ASC
            """)
    List<RentalItem> findPendingReturnsByEquipmentId(
            @Param("equipmentId") UUID equipmentId,
            @Param("statuses") List<RentalStatus> statuses);

    @Query("""
            SELECT COUNT(ri)
            FROM RentalItem ri
            WHERE ri.rental.id = :rentalId
              AND NOT EXISTS (
                  SELECT 1 FROM ReturnOperation ro WHERE ro.rentalItem = ri AND ro.received = true
              )
            """)
    long countPendingByRentalId(@Param("rentalId") UUID rentalId);
}
