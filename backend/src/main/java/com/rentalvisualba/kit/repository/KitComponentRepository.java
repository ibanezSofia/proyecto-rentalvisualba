package com.rentalvisualba.kit.repository;
import com.rentalvisualba.kit.entity.KitComponent;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KitComponentRepository extends JpaRepository<KitComponent, KitComponent.Id> {
    List<KitComponent> findByEquipmentId(UUID equipmentId);
}
