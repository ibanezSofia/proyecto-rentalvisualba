package com.rentalvisualba.kit.repository;
import com.rentalvisualba.kit.entity.Kit;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KitRepository extends JpaRepository<Kit, UUID> {
    Optional<Kit> findByKitCode(String code);
    List<Kit> findByComponentsEquipmentId(UUID equipmentId);

    @Query("""
        select distinct kit
        from Kit kit
        left join fetch kit.components component
        left join fetch component.equipment
        where kit.id in :ids
        """)
    List<Kit> findDetailedByIdIn(@Param("ids") Collection<UUID> ids);

    @org.springframework.data.jpa.repository.Query(value = "SELECT nextval('kit_code_seq')", nativeQuery = true)
    long nextCodeNumber();
}
