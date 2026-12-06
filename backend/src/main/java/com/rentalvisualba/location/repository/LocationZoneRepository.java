package com.rentalvisualba.location.repository;
import com.rentalvisualba.location.entity.LocationZone;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationZoneRepository extends JpaRepository<LocationZone, UUID> {
    Optional<LocationZone> findByNameIgnoreCase(String name);
    List<LocationZone> findByActiveTrueOrderByNameAsc();
}
