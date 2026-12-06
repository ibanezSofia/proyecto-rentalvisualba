package com.rentalvisualba.customeruser.repository;

import com.rentalvisualba.customeruser.entity.CustomerUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerUserRepository extends JpaRepository<CustomerUser, UUID> {
    @EntityGraph(attributePaths = "client")
    Optional<CustomerUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
