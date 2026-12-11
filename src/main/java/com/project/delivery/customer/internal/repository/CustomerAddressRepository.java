package com.project.delivery.customer.internal.repository;

import com.project.delivery.customer.internal.entity.CustomerAddress;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    @Query("""
            select address
            from CustomerAddress address
            where address.customer.id = :customerId
            order by address.isDefault desc, address.createdAt desc
            """)
    List<CustomerAddress> findAllByCustomerId(@Param("customerId") Long customerId);

    long countByCustomerId(Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select address
            from CustomerAddress address
            where address.id = :addressId
              and address.customer.id = :customerId
            """)
    Optional<CustomerAddress> findByIdAndCustomerIdForUpdate(
            @Param("addressId") Long addressId,
            @Param("customerId") Long customerId
    );

    Optional<CustomerAddress> findByIdAndCustomerId(
            Long addressId,
            Long customerId
    );

    List<CustomerAddress> findAllByCustomerIdAndIsDefaultTrue(Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerAddress> findFirstByCustomerIdAndIdNotOrderByCreatedAtAsc(
            Long customerId,
            Long excludedAddressId
    );

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
        select address
        from CustomerAddress address
        where address.id = :addressId
          and address.customer.id = :customerId
        """)
    Optional<CustomerAddress> findByIdAndCustomerIdForOrderSnapshot(
            @Param("addressId") Long addressId,
            @Param("customerId") Long customerId
    );
}
