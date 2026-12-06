package com.rentalvisualba.client.repository;

import com.rentalvisualba.client.entity.Client;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, UUID> {
    Optional<Client> findByEmailIgnoreCase(String email);
    boolean existsByDocumentNumber(String documentNumber);

    List<Client> findAllByActiveTrueOrderByDisplayNameAsc();

    @Query("""
        select case when count(c) > 0 then true else false end
        from Client c
        where lower(trim(c.email)) = :value and (:excludeId is null or c.id <> :excludeId)
        """)
    boolean existsByNormalizedEmail(@Param("value") String value, @Param("excludeId") UUID excludeId);

    @Query("""
        select case when count(c) > 0 then true else false end
        from Client c
        where trim(c.phone) = :value and (:excludeId is null or c.id <> :excludeId)
        """)
    boolean existsByNormalizedPhone(@Param("value") String value, @Param("excludeId") UUID excludeId);

    @Query("""
        select case when count(c) > 0 then true else false end
        from Client c
        where trim(c.documentNumber) = :value and (:excludeId is null or c.id <> :excludeId)
        """)
    boolean existsByNormalizedDocumentNumber(@Param("value") String value, @Param("excludeId") UUID excludeId);

    @Query(
        value = """
            select c from Client c
            where c.active = :active
              and (
                :search = '' or
                lower(trim(c.displayName)) like lower(concat('%', :search, '%')) or
                lower(trim(c.email)) like lower(concat('%', :search, '%')) or
                lower(trim(c.phone)) like lower(concat('%', :search, '%')) or
                lower(trim(c.documentNumber)) like lower(concat('%', :search, '%'))
              )
            """,
        countQuery = """
            select count(c) from Client c
            where c.active = :active
              and (
                :search = '' or
                lower(trim(c.displayName)) like lower(concat('%', :search, '%')) or
                lower(trim(c.email)) like lower(concat('%', :search, '%')) or
                lower(trim(c.phone)) like lower(concat('%', :search, '%')) or
                lower(trim(c.documentNumber)) like lower(concat('%', :search, '%'))
              )
            """
    )
    Page<Client> searchByActiveAndFields(
        @Param("active") boolean active,
        @Param("search") String search,
        Pageable pageable
    );
}
