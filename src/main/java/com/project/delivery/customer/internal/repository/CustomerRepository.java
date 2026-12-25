package com.project.delivery.customer.internal.repository;

import com.project.delivery.customer.internal.entity.Customer;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {
    Optional<Customer> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByKeycloakUserId(String keycloakUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select customer from Customer customer where customer.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Long id);

    boolean existsByUsernameAndIdNot(String username, Long id);

    @Query("""
        select customer.id
        from Customer customer
        where customer.keycloakSyncPending = true
          and customer.id > :afterId
        order by customer.id
        """)
    List<Long> findKeycloakSyncPendingIds(
            @Param("afterId") Long afterId,
            Pageable pageable
    );

    @Query("""
        select customer.id
        from Customer customer
        where customer.accountStatus = com.project.delivery.core.constant.AccountStatus.SUSPENDED
          and customer.suspendedUntil <= :now
          and customer.id > :afterId
        order by customer.id
        """)
    List<Long> findExpiredSuspensionIds(
            @Param("now") Instant now,
            @Param("afterId") Long afterId,
            Pageable pageable
    );
}
