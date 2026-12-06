package com.rentalvisualba.customeruser.repository;

import com.rentalvisualba.customeruser.entity.CustomerSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerSessionRepository extends JpaRepository<CustomerSession, UUID> {
    @EntityGraph(attributePaths = {"customerUser", "customerUser.client"})
    @Query("""
        select customerSession
        from CustomerSession customerSession
        where customerSession.tokenHash = :tokenHash
          and customerSession.revokedAt is null
          and customerSession.expiresAt > :now
          and customerSession.customerUser.enabled = true
        """)
    Optional<CustomerSession> findActiveByTokenHash(
        @Param("tokenHash") String tokenHash,
        @Param("now") Instant now
    );

    Optional<CustomerSession> findByTokenHashAndRevokedAtIsNull(String tokenHash);
}
